package com.interstudy.pix.key;

import com.interstudy.pix.shared.BusinessRuleException;

public class PixKeyRuleException extends BusinessRuleException {

    PixKeyRuleException(String code, String message) {
        super(code, message);
    }
}
