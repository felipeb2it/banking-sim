package com.bankingsim.card.invoice;

public enum InvoiceStatus {
    /** Receiving items. */
    OPEN,
    /** Closed: amount defined, awaiting payment. */
    CLOSED,
    PAID
}
