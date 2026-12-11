package com.interstudy.account.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.interstudy.account.AccountEntry;
import com.interstudy.account.EntryType;

public record EntryResponse(
        UUID id,
        UUID accountId,
        EntryType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String description,
        String referenceId,
        Instant createdAt) {

    static EntryResponse from(AccountEntry entry) {
        return new EntryResponse(entry.getId(), entry.getAccountId(), entry.getType(), entry.getAmount(),
                entry.getBalanceAfter(), entry.getDescription(), entry.getReferenceId(), entry.getCreatedAt());
    }
}
