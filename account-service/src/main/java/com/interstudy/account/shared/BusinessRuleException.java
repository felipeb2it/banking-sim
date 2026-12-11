package com.interstudy.account.shared;

/**
 * Violação de uma regra de negócio. É respondida com HTTP 422 e um {@code code} estável,
 * que os outros serviços usam para decidir o que fazer.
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
