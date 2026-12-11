package com.bankingsim.pix.shared;

/**
 * Resource does not exist. Answered with HTTP 404.
 */
public abstract class ResourceNotFoundException extends RuntimeException {

    protected ResourceNotFoundException(String message) {
        super(message);
    }
}
