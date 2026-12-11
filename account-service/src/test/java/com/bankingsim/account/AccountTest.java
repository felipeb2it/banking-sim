package com.bankingsim.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class AccountTest {

    private final Instant now = Instant.parse("2026-12-02T12:00:00Z");

    @Test
    void creditIncreasesBalanceAndRecordsBalanceAfter() {
        Account account = Account.open("12345678", "Maria", "12345678901", now);

        AccountEntry entry = account.credit(new BigDecimal("100.00"), "Deposit", "ref-1", now);

        assertThat(account.getBalance()).isEqualByComparingTo("100.00");
        assertThat(entry.getType()).isEqualTo(EntryType.CREDIT);
        assertThat(entry.getBalanceAfter()).isEqualByComparingTo("100.00");
    }

    @Test
    void debitDecreasesBalance() {
        Account account = Account.open("12345678", "Maria", "12345678901", now);
        account.credit(new BigDecimal("100.00"), "Deposit", "ref-1", now);

        account.debit(new BigDecimal("30.50"), "Purchase", "ref-2", now);

        assertThat(account.getBalance()).isEqualByComparingTo("69.50");
    }

    @Test
    void debitWithoutEnoughFundsIsRejectedAndBalanceIsKept() {
        Account account = Account.open("12345678", "Maria", "12345678901", now);
        account.credit(new BigDecimal("10.00"), "Deposit", "ref-1", now);

        assertThatThrownBy(() -> account.debit(new BigDecimal("10.01"), "Purchase", "ref-2", now))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(account.getBalance()).isEqualByComparingTo("10.00");
    }

    @Test
    void nonPositiveAmountsAreRejected() {
        Account account = Account.open("12345678", "Maria", "12345678901", now);

        assertThatThrownBy(() -> account.credit(BigDecimal.ZERO, "x", "ref", now))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
