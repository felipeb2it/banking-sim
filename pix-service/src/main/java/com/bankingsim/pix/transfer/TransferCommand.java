package com.bankingsim.pix.transfer;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Pix transfer request.
 *
 * @param idempotencyKey optional; repeating the request with the same key does not create a second transfer
 * @param chargeId       set when the transfer pays a Pix charge
 */
public record TransferCommand(
        UUID payerAccountId,
        String payeeKey,
        BigDecimal amount,
        String description,
        String idempotencyKey,
        UUID chargeId) {
}
