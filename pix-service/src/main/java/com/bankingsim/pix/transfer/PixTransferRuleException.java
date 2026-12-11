package com.bankingsim.pix.transfer;

import com.bankingsim.pix.shared.BusinessRuleException;

public class PixTransferRuleException extends BusinessRuleException {

    PixTransferRuleException(String code, String message) {
        super(code, message);
    }
}
