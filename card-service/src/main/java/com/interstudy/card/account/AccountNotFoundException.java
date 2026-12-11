package com.interstudy.card.account;

import java.util.UUID;

import com.interstudy.card.shared.ResourceNotFoundException;

public class AccountNotFoundException extends ResourceNotFoundException {

    public AccountNotFoundException(UUID accountId) {
        super("Conta %s não encontrada".formatted(accountId));
    }
}
