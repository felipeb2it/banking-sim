package com.bankingsim.card.invoice;

import com.bankingsim.card.shared.BusinessRuleException;

public class InvoiceRuleException extends BusinessRuleException {

    InvoiceRuleException(String code, String message) {
        super(code, message);
    }
}
