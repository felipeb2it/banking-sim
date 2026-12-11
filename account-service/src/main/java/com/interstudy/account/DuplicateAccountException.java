package com.interstudy.account;

import com.interstudy.account.shared.BusinessRuleException;

public class DuplicateAccountException extends BusinessRuleException {

    public DuplicateAccountException() {
        super("DUPLICATE_ACCOUNT", "Já existe uma conta para este documento");
    }
}
