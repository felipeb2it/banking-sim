package com.bankingsim.card.invoice;

import java.util.UUID;

import com.bankingsim.card.shared.ResourceNotFoundException;

public class InvoiceNotFoundException extends ResourceNotFoundException {

    public InvoiceNotFoundException(UUID invoiceId) {
        super("Invoice %s not found".formatted(invoiceId));
    }
}
