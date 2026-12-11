package com.interstudy.pix.transfer;

import java.util.UUID;

import com.interstudy.pix.shared.ResourceNotFoundException;

public class PixTransferNotFoundException extends ResourceNotFoundException {

    public PixTransferNotFoundException(UUID id) {
        super("Transferência Pix %s não encontrada".formatted(id));
    }
}
