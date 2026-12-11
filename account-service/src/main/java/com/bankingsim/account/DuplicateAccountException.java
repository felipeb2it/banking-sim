package com.bankingsim.account;

import com.bankingsim.account.shared.BusinessRuleException;

public class DuplicateAccountException extends BusinessRuleException {

    public DuplicateAccountException() {
        super("DUPLICATE_ACCOUNT", "An account already exists for this document");
    }
}
