package com.bankingsim.pix.transfer;

public enum PixTransferStatus {
    /** Created; debit and credit not yet confirmed. Can be resumed with the same Idempotency-Key. */
    PENDING,
    COMPLETED,
    FAILED
}
