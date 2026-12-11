package com.bankingsim.card.creditcard;

import java.util.UUID;

import com.bankingsim.card.shared.ResourceNotFoundException;

public class CreditCardNotFoundException extends ResourceNotFoundException {

    public CreditCardNotFoundException(UUID cardId) {
        super("Card %s not found".formatted(cardId));
    }
}
