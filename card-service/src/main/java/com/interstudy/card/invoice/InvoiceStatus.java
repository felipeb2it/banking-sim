package com.interstudy.card.invoice;

public enum InvoiceStatus {
    /** Recebendo lançamentos. */
    OPEN,
    /** Fechada: valor definido, aguardando pagamento. */
    CLOSED,
    PAID
}
