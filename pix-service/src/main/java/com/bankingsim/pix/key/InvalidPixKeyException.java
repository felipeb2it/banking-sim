package com.bankingsim.pix.key;

import com.bankingsim.pix.shared.BusinessRuleException;

public class InvalidPixKeyException extends BusinessRuleException {

    public InvalidPixKeyException(String message) {
        super("INVALID_PIX_KEY", message);
    }
}
