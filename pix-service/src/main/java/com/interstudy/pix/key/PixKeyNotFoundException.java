package com.interstudy.pix.key;

import com.interstudy.pix.shared.ResourceNotFoundException;

public class PixKeyNotFoundException extends ResourceNotFoundException {

    public PixKeyNotFoundException(String keyValue) {
        super("Chave Pix '%s' não encontrada".formatted(keyValue));
    }
}
