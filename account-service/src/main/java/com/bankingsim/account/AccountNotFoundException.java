package com.bankingsim.account;

import java.util.UUID;

import com.bankingsim.account.shared.ResourceNotFoundException;

public class AccountNotFoundException extends ResourceNotFoundException {

    public AccountNotFoundException(UUID accountId) {
        super("Account %s not found".formatted(accountId));
    }
}
