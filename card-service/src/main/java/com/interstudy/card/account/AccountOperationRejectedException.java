package com.interstudy.card.account;

import com.interstudy.card.shared.BusinessRuleException;

/**
 * O account-service recusou a operação por regra de negócio (ex.: INSUFFICIENT_FUNDS).
 * O código de erro original é preservado.
 */
public class AccountOperationRejectedException extends BusinessRuleException {

    public AccountOperationRejectedException(String code, String message) {
        super(code, message);
    }
}
