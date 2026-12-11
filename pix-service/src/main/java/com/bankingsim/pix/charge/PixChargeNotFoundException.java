package com.bankingsim.pix.charge;

import com.bankingsim.pix.shared.ResourceNotFoundException;

public class PixChargeNotFoundException extends ResourceNotFoundException {

    public PixChargeNotFoundException(String txid) {
        super("Pix charge '%s' not found".formatted(txid));
    }
}
