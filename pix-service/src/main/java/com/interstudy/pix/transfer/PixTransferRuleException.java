package com.interstudy.pix.transfer;

import com.interstudy.pix.shared.BusinessRuleException;

public class PixTransferRuleException extends BusinessRuleException {

    PixTransferRuleException(String code, String message) {
        super(code, message);
    }
}
