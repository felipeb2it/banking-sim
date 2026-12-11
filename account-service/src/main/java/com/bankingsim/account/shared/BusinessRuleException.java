package com.bankingsim.account.shared;

/**
 * Business rule violation. Answered with HTTP 422 and a stable {@code code},
 * which the other services use to decide what to do.
 */
public abstract class BusinessRuleException extends RuntimeException {

    private final String code;

    protected BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
