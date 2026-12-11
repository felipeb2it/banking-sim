package com.interstudy.card.invoice;

import java.util.UUID;

import com.interstudy.card.shared.ResourceNotFoundException;

public class InvoiceNotFoundException extends ResourceNotFoundException {

    public InvoiceNotFoundException(UUID invoiceId) {
        super("Fatura %s não encontrada".formatted(invoiceId));
    }
}
