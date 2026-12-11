package com.interstudy.account;

import java.util.UUID;

import com.interstudy.account.shared.ResourceNotFoundException;

public class AccountNotFoundException extends ResourceNotFoundException {

    public AccountNotFoundException(UUID accountId) {
        super("Conta %s não encontrada".formatted(accountId));
    }
}
