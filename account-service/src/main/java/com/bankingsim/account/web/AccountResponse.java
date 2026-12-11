package com.bankingsim.account.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.bankingsim.account.Account;

public record AccountResponse(
        UUID id,
        String agency,
        String number,
        String holderName,
        String holderDocument,
        BigDecimal balance,
        Instant createdAt) {

    static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getAgency(), account.getNumber(),
                account.getHolderName(), account.getHolderDocument(), account.getBalance(), account.getCreatedAt());
    }
}
