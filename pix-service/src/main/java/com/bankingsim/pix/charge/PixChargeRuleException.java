package com.bankingsim.pix.charge;

import com.bankingsim.pix.shared.BusinessRuleException;

public class PixChargeRuleException extends BusinessRuleException {

    PixChargeRuleException(String code, String message) {
        super(code, message);
    }
}
