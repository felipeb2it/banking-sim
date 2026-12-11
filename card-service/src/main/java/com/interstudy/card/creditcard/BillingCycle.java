package com.interstudy.card.creditcard;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Ciclo de faturamento do cartão. A fatura do mês M vence no dia {@code dueDay} de M
 * e fecha {@value #CLOSING_DAYS_BEFORE_DUE} dias antes. Compras feitas a partir do fechamento
 * entram na fatura seguinte.
 */
public record BillingCycle(int dueDay) {

    public static final int CLOSING_DAYS_BEFORE_DUE = 7;

    public BillingCycle {
        if (dueDay < 1 || dueDay > 28) {
            throw new IllegalArgumentException("O dia de vencimento deve estar entre 1 e 28");
        }
    }

    public LocalDate dueDate(YearMonth referenceMonth) {
        return referenceMonth.atDay(dueDay);
    }

    public LocalDate closingDate(YearMonth referenceMonth) {
        return dueDate(referenceMonth).minusDays(CLOSING_DAYS_BEFORE_DUE);
    }

    /**
     * Mês de referência da fatura que recebe uma compra feita na data informada:
     * a primeira fatura cujo fechamento é posterior à data.
     */
    public YearMonth referenceMonthFor(LocalDate purchaseDate) {
        YearMonth month = YearMonth.from(purchaseDate);
        while (!purchaseDate.isBefore(closingDate(month))) {
            month = month.plusMonths(1);
        }
        return month;
    }
}
