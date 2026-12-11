package com.interstudy.pix.charge;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.interstudy.pix.key.PixKey;
import com.interstudy.pix.key.PixKeyService;
import com.interstudy.pix.transfer.PixTransfer;
import com.interstudy.pix.transfer.PixTransferService;
import com.interstudy.pix.transfer.TransferCommand;

@Service
public class PixChargeService {

    private final PixChargeRepository charges;
    private final PixKeyService keyService;
    private final PixTransferService transferService;
    private final Clock clock;

    PixChargeService(PixChargeRepository charges, PixKeyService keyService, PixTransferService transferService,
            Clock clock) {
        this.charges = charges;
        this.keyService = keyService;
        this.transferService = transferService;
        this.clock = clock;
    }

    @Transactional
    public PixCharge create(String receiverKey, BigDecimal amount, String description, Duration expiresIn) {
        PixKey key = keyService.findByValue(receiverKey);
        return charges.save(new PixCharge(key, amount, description, expiresIn, clock.instant()));
    }

    @Transactional(readOnly = true)
    public PixCharge get(String txid) {
        return charges.findByTxid(txid).orElseThrow(() -> new PixChargeNotFoundException(txid));
    }

    /**
     * Paga a cobrança com uma transferência Pix para a chave do recebedor.
     * A cobrança passa para PROCESSING antes da transferência: o lock otimista ({@code @Version})
     * garante que, entre pagamentos simultâneos, só um vença; os demais recebem 409.
     */
    public PixTransfer pay(String txid, UUID payerAccountId, String idempotencyKey) {
        PixCharge charge = get(txid);
        charge.startPayment(clock.instant());
        charge = charges.saveAndFlush(charge);

        try {
            PixTransfer transfer = transferService.transfer(new TransferCommand(payerAccountId,
                    charge.getReceiverKey(), charge.getAmount(), "Pagamento da cobrança " + txid, idempotencyKey,
                    charge.getId()));
            if (transfer.isCompleted()) {
                charge.markPaid(transfer.getId(), clock.instant());
            } else {
                charge.releasePayment();
            }
            charges.save(charge);
            return transfer;
        } catch (RuntimeException ex) {
            charge.releasePayment();
            charges.save(charge);
            throw ex;
        }
    }
}
