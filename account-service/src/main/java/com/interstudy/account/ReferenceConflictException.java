package com.interstudy.account;

import com.interstudy.account.shared.BusinessRuleException;

public class ReferenceConflictException extends BusinessRuleException {

    public ReferenceConflictException(String referenceId) {
        super("REFERENCE_CONFLICT",
                "O referenceId '%s' já foi usado em uma movimentação com outro valor".formatted(referenceId));
    }
}
