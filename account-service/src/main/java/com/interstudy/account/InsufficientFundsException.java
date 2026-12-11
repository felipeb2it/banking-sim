package com.interstudy.account;

import java.math.BigDecimal;
import java.util.UUID;

import com.interstudy.account.shared.BusinessRuleException;

public class InsufficientFundsException extends BusinessRuleException {

    public static final String CODE = "INSUFFICIENT_FUNDS";

    public InsufficientFundsException(UUID accountId, BigDecimal amount) {
        super(CODE, "Saldo insuficiente na conta %s para debitar %s".formatted(accountId, amount));
    }
}
