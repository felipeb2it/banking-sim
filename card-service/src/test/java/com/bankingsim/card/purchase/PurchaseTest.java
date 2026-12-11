package com.bankingsim.card.purchase;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class PurchaseTest {

    @Test
    void roundingDifferenceGoesToFirstInstallment() {
        Purchase purchase = Purchase.approved(UUID.randomUUID(), "Store", new BigDecimal("100.00"), 3, Instant.now());

        assertThat(purchase.installmentAmounts())
                .containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
    }

    @Test
    void installmentsAlwaysAddUpToTotal() {
        Purchase purchase = Purchase.approved(UUID.randomUUID(), "Store", new BigDecimal("1234.57"), 12, Instant.now());

        assertThat(purchase.installmentAmounts().stream().reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("1234.57");
    }
}
