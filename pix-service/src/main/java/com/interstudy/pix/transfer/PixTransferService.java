package com.interstudy.pix.transfer;

import java.time.Clock;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.interstudy.pix.account.AccountGateway;
import com.interstudy.pix.account.AccountNotFoundException;
import com.interstudy.pix.account.AccountOperationRejectedException;
import com.interstudy.pix.account.AccountView;
import com.interstudy.pix.key.PixKey;
import com.interstudy.pix.key.PixKeyService;

/**
 * Orquestra a transferência Pix como uma saga:
 * <ol>
 *   <li>registra a transferência como PENDING;</li>
 *   <li>debita o pagador no account-service;</li>
 *   <li>credita o recebedor; se falhar, estorna o pagador (compensação);</li>
 *   <li>marca COMPLETED ou FAILED.</li>
 * </ol>
 * Não há transação de banco abrangendo as chamadas HTTP: cada passo é persistido isoladamente,
 * e as movimentações são idempotentes pelo endToEndId. Por isso, uma transferência que ficou PENDING
 * (ex.: o account-service caiu) é retomada com segurança quando o cliente repete a Idempotency-Key.
 */
@Service
public class PixTransferService {

    private static final Logger log = LoggerFactory.getLogger(PixTransferService.class);

    private final PixTransferRepository transfers;
    private final PixKeyService keyService;
    private final AccountGateway accounts;
    private final Clock clock;

    PixTransferService(PixTransferRepository transfers, PixKeyService keyService, AccountGateway accounts,
            Clock clock) {
        this.transfers = transfers;
        this.keyService = keyService;
        this.accounts = accounts;
        this.clock = clock;
    }

    public PixTransfer transfer(TransferCommand command) {
        if (command.idempotencyKey() != null) {
            var existing = transfers.findByIdempotencyKey(command.idempotencyKey());
            if (existing.isPresent()) {
                return resume(existing.get(), command);
            }
        }

        PixKey payeeKey = keyService.findByValue(command.payeeKey());
        if (payeeKey.getAccountId().equals(command.payerAccountId())) {
            throw new PixTransferRuleException("SAME_ACCOUNT", "Pagador e recebedor não podem ser a mesma conta");
        }
        AccountView payer = accounts.get(command.payerAccountId());

        PixTransfer transfer = transfers.save(new PixTransfer(command, payer.holderName(),
                payeeKey.getAccountId(), payeeKey.getOwnerName(), clock.instant()));
        return process(transfer);
    }

    public PixTransfer get(UUID id) {
        return transfers.findById(id).orElseThrow(() -> new PixTransferNotFoundException(id));
    }

    public Page<PixTransfer> listByAccount(UUID accountId, Pageable pageable) {
        return transfers.findByPayerAccountIdOrPayeeAccountId(accountId, accountId, pageable);
    }

    private PixTransfer resume(PixTransfer transfer, TransferCommand command) {
        if (!transfer.matches(command)) {
            throw new PixTransferRuleException("IDEMPOTENCY_KEY_REUSED",
                    "A Idempotency-Key informada já foi usada em outra transferência");
        }
        return transfer.isPending() ? process(transfer) : transfer;
    }

    private PixTransfer process(PixTransfer transfer) {
        String referenceId = transfer.getEndToEndId();

        try {
            accounts.debit(transfer.getPayerAccountId(), transfer.getAmount(),
                    "Pix enviado para " + transfer.getPayeeName(), referenceId);
        } catch (AccountOperationRejectedException ex) {
            transfer.fail(ex.code(), clock.instant());
            return transfers.save(transfer);
        }

        try {
            accounts.credit(transfer.getPayeeAccountId(), transfer.getAmount(),
                    "Pix recebido de " + transfer.getPayerName(), referenceId);
        } catch (AccountOperationRejectedException | AccountNotFoundException ex) {
            log.warn("Crédito do Pix {} recusado; estornando o pagador", referenceId, ex);
            accounts.credit(transfer.getPayerAccountId(), transfer.getAmount(),
                    "Estorno Pix " + referenceId, referenceId + "-REFUND");
            transfer.fail("PAYEE_CREDIT_FAILED", clock.instant());
            return transfers.save(transfer);
        }

        transfer.complete(clock.instant());
        return transfers.save(transfer);
    }
}
