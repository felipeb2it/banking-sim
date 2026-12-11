package com.interstudy.pix.key;

import com.interstudy.pix.shared.BusinessRuleException;

public class InvalidPixKeyException extends BusinessRuleException {

    public InvalidPixKeyException(String message) {
        super("INVALID_PIX_KEY", message);
    }
}
