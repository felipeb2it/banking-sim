package com.bankingsim.account;

import com.bankingsim.account.shared.BusinessRuleException;

public class ReferenceConflictException extends BusinessRuleException {

    public ReferenceConflictException(String referenceId) {
        super("REFERENCE_CONFLICT",
                "referenceId '%s' was already used in a movement with a different amount".formatted(referenceId));
    }
}
