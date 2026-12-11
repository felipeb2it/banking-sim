package com.interstudy.account.shared;

/**
 * Recurso inexistente. É respondida com HTTP 404.
 */
public abstract class ResourceNotFoundException extends RuntimeException {

    protected ResourceNotFoundException(String message) {
        super(message);
    }
}
