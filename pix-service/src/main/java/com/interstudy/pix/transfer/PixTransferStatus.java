package com.interstudy.pix.transfer;

public enum PixTransferStatus {
    /** Criada; débito e crédito ainda não confirmados. Pode ser retomada com a mesma Idempotency-Key. */
    PENDING,
    COMPLETED,
    FAILED
}
