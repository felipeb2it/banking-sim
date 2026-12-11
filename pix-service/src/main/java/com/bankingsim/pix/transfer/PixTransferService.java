package com.bankingsim.pix.transfer;

import java.time.Clock;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.bankingsim.pix.account.AccountGateway;
import com.bankingsim.pix.account.AccountNotFoundException;
import com.bankingsim.pix.account.AccountOperationRejectedException;
import com.bankingsim.pix.account.AccountView;
import com.bankingsim.pix.key.PixKey;
import com.bankingsim.pix.key.PixKeyService;

/**
 * Orchestrates the Pix transfer as a saga:
 * <ol>
 *   <li>records the transfer as PENDING;</li>
 *   <li>debits the payer in account-service;</li>
 *   <li>credits the payee; if that fails, refunds the payer (compensation);</li>
 *   <li>marks it COMPLETED or FAILED.</li>
 * </ol>
 * There is no database transaction spanning the HTTP calls: each step is persisted on its own,
 * and the movements are idempotent by endToEndId. Therefore a transfer left PENDING
 * (e.g. account-service went down) is safely resumed when the client repeats the Idempotency-Key.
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
            throw new PixTransferRuleException("SAME_ACCOUNT", "Payer and payee cannot be the same account");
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
                    "The given Idempotency-Key was already used for a different transfer");
        }
        return transfer.isPending() ? process(transfer) : transfer;
    }

    private PixTransfer process(PixTransfer transfer) {
        String referenceId = transfer.getEndToEndId();

        try {
            accounts.debit(transfer.getPayerAccountId(), transfer.getAmount(),
                    "Pix sent to " + transfer.getPayeeName(), referenceId);
        } catch (AccountOperationRejectedException ex) {
            transfer.fail(ex.code(), clock.instant());
            return transfers.save(transfer);
        }

        try {
            accounts.credit(transfer.getPayeeAccountId(), transfer.getAmount(),
                    "Pix received from " + transfer.getPayerName(), referenceId);
        } catch (AccountOperationRejectedException | AccountNotFoundException ex) {
            log.warn("Credit for Pix {} rejected; refunding the payer", referenceId, ex);
            accounts.credit(transfer.getPayerAccountId(), transfer.getAmount(),
                    "Pix refund " + referenceId, referenceId + "-REFUND");
            transfer.fail("PAYEE_CREDIT_FAILED", clock.instant());
            return transfers.save(transfer);
        }

        transfer.complete(clock.instant());
        return transfers.save(transfer);
    }
}
