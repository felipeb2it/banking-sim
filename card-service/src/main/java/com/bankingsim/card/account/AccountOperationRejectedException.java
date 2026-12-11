package com.bankingsim.card.account;

import com.bankingsim.card.shared.BusinessRuleException;

/**
 * account-service rejected the operation due to a business rule (e.g. INSUFFICIENT_FUNDS).
 * The original error code is preserved.
 */
public class AccountOperationRejectedException extends BusinessRuleException {

    public AccountOperationRejectedException(String code, String message) {
        super(code, message);
    }
}
