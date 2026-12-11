package com.interstudy.card.creditcard;

import java.util.UUID;

import com.interstudy.card.shared.ResourceNotFoundException;

public class CreditCardNotFoundException extends ResourceNotFoundException {

    public CreditCardNotFoundException(UUID cardId) {
        super("Cartão %s não encontrado".formatted(cardId));
    }
}
