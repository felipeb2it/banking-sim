package com.bankingsim.pix.key;

import com.bankingsim.pix.shared.ResourceNotFoundException;

public class PixKeyNotFoundException extends ResourceNotFoundException {

    public PixKeyNotFoundException(String keyValue) {
        super("Pix key '%s' not found".formatted(keyValue));
    }
}
