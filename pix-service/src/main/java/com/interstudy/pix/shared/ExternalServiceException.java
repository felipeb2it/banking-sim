package com.interstudy.pix.shared;

/**
 * Falha de infraestrutura ao chamar outro serviço (indisponível, timeout, erro 5xx).
 * É respondida com HTTP 503: a operação pode ser repetida com a mesma Idempotency-Key.
 */
public class ExternalServiceException extends RuntimeException {

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
