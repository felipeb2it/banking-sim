package com.interstudy.card.invoice;

import com.interstudy.card.shared.BusinessRuleException;

public class InvoiceRuleException extends BusinessRuleException {

    InvoiceRuleException(String code, String message) {
        super(code, message);
    }
}
