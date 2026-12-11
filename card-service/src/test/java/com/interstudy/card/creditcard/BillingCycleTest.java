package com.interstudy.card.creditcard;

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

    @ParameterizedTest(name = "vencimento dia {0}, compra em {1} -> fatura {2}")
    @CsvSource({
            "15, 2026-12-07, 2026-12", // antes do fechamento (08/12): fatura de dezembro
            "15, 2026-12-08, 2027-01", // no dia do fechamento: já vai para a próxima
            "15, 2026-12-31, 2027-01",
            "5,  2026-12-01, 2027-01", // fechamento de dez/26 foi em 28/11
            "5,  2026-11-30, 2027-01", // fatura de dez/26 fechou em 28/11; jan/27 fecha em 29/12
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
