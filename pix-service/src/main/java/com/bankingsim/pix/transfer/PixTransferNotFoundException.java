package com.bankingsim.pix.transfer;

import java.util.UUID;

import com.bankingsim.pix.shared.ResourceNotFoundException;

public class PixTransferNotFoundException extends ResourceNotFoundException {

    public PixTransferNotFoundException(UUID id) {
        super("Pix transfer %s not found".formatted(id));
    }
}
