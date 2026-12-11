package com.bankingsim.pix.charge;

public enum PixChargeStatus {
    ACTIVE,
    /** A payment is in progress; prevents simultaneous payments of the same charge. */
    PROCESSING,
    PAID,
    /** Computed on read: an active charge whose expiration has passed. */
    EXPIRED
}
