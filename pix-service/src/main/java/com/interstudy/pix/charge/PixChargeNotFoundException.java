package com.interstudy.pix.charge;

import com.interstudy.pix.shared.ResourceNotFoundException;

public class PixChargeNotFoundException extends ResourceNotFoundException {

    public PixChargeNotFoundException(String txid) {
        super("Cobrança Pix '%s' não encontrada".formatted(txid));
    }
}
