package com.bankingsim.pix.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PixTransferResponse(
        UUID id,
        String endToEndId,
        UUID payerAccountId,
        String payerName,
        UUID payeeAccountId,
        String payeeName,
        String payeeKey,
        BigDecimal amount,
        String description,
        UUID chargeId,
        PixTransferStatus status,
        String failureReason,
        Instant createdAt,
        Instant finishedAt) {

    public static PixTransferResponse from(PixTransfer t) {
        return new PixTransferResponse(t.getId(), t.getEndToEndId(), t.getPayerAccountId(), t.getPayerName(),
                t.getPayeeAccountId(), t.getPayeeName(), t.getPayeeKey(), t.getAmount(), t.getDescription(),
                t.getChargeId(), t.getStatus(), t.getFailureReason(), t.getCreatedAt(), t.getFinishedAt());
    }
}
