package com.bankingsim.card.creditcard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class BillingCycleTest {

    @Test
    void closesSevenDaysBeforeDueDate() {
        BillingCycle cycle = new BillingCycle(15);

        assertThat(cycle.dueDate(YearMonth.of(2026, 12))).isEqualTo(LocalDate.of(2026, 12, 15));
        assertThat(cycle.closingDate(YearMonth.of(2026, 12))).isEqualTo(LocalDate.of(2026, 12, 8));
    }

    @ParameterizedTest(name = "due day {0}, purchase on {1} -> invoice {2}")
    @CsvSource({
            "15, 2026-12-07, 2026-12", // before closing (Dec 8): December invoice
            "15, 2026-12-08, 2027-01", // on the closing day: goes to the next one
            "15, 2026-12-31, 2027-01",
            "5,  2026-12-01, 2027-01", // the Dec/26 invoice closed on Nov 28
            "5,  2026-11-30, 2027-01", // Dec/26 invoice closed on Nov 28; Jan/27 closes on Dec 29
            "28, 2026-02-20, 2026-02",
    })
    void assignsPurchaseToFirstInvoiceStillOpen(int dueDay, LocalDate purchaseDate, YearMonth expected) {
        assertThat(new BillingCycle(dueDay).referenceMonthFor(purchaseDate)).isEqualTo(expected);
    }

    @Test
    void rejectsDueDayThatDoesNotExistInEveryMonth() {
        assertThatThrownBy(() -> new BillingCycle(31)).isInstanceOf(IllegalArgumentException.class);
    }
}
