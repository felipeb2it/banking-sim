package com.bankingsim.card.shared;

/**
 * Infrastructure failure when calling another service (unavailable, timeout, 5xx error).
 * Answered with HTTP 503: the operation can be retried.
 */
public class ExternalServiceException extends RuntimeException {

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
