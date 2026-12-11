package com.interstudy.pix.account;

import com.interstudy.pix.shared.BusinessRuleException;

/**
 * O account-service recusou a operação por regra de negócio (ex.: INSUFFICIENT_FUNDS).
 * O código de erro original é preservado.
 */
public class AccountOperationRejectedException extends BusinessRuleException {

    public AccountOperationRejectedException(String code, String message) {
        super(code, message);
    }
}
