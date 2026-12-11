package com.interstudy.pix.charge;

import com.interstudy.pix.shared.BusinessRuleException;

public class PixChargeRuleException extends BusinessRuleException {

    PixChargeRuleException(String code, String message) {
        super(code, message);
    }
}
