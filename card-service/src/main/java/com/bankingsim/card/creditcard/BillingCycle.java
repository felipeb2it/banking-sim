package com.bankingsim.card.creditcard;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Card billing cycle. The invoice for month M is due on day {@code dueDay} of M
 * and closes {@value #CLOSING_DAYS_BEFORE_DUE} days earlier. Purchases made on or after the closing date
 * go to the next invoice.
 */
public record BillingCycle(int dueDay) {

    public static final int CLOSING_DAYS_BEFORE_DUE = 7;

    public BillingCycle {
        if (dueDay < 1 || dueDay > 28) {
            throw new IllegalArgumentException("The due day must be between 1 and 28");
        }
    }

    public LocalDate dueDate(YearMonth referenceMonth) {
        return referenceMonth.atDay(dueDay);
    }

    public LocalDate closingDate(YearMonth referenceMonth) {
        return dueDate(referenceMonth).minusDays(CLOSING_DAYS_BEFORE_DUE);
    }

    /**
     * Reference month of the invoice that receives a purchase made on the given date:
     * the first invoice whose closing date is after that date.
     */
    public YearMonth referenceMonthFor(LocalDate purchaseDate) {
        YearMonth month = YearMonth.from(purchaseDate);
        while (!purchaseDate.isBefore(closingDate(month))) {
            month = month.plusMonths(1);
        }
        return month;
    }
}
