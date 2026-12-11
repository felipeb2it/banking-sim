package com.bankingsim.account;

import java.math.BigDecimal;
import java.util.UUID;

import com.bankingsim.account.shared.BusinessRuleException;

public class InsufficientFundsException extends BusinessRuleException {

    public static final String CODE = "INSUFFICIENT_FUNDS";

    public InsufficientFundsException(UUID accountId, BigDecimal amount) {
        super(CODE, "Insufficient funds in account %s to debit %s".formatted(accountId, amount));
    }
}
