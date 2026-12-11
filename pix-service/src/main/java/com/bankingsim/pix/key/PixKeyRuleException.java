package com.bankingsim.pix.key;

import com.bankingsim.pix.shared.BusinessRuleException;

public class PixKeyRuleException extends BusinessRuleException {

    PixKeyRuleException(String code, String message) {
        super(code, message);
    }
}
