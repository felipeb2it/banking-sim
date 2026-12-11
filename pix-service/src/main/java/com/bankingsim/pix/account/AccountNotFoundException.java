package com.bankingsim.pix.account;

import java.util.UUID;

import com.bankingsim.pix.shared.ResourceNotFoundException;

public class AccountNotFoundException extends ResourceNotFoundException {

    public AccountNotFoundException(UUID accountId) {
        super("Account %s not found".formatted(accountId));
    }
}
