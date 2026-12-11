package com.interstudy.card.invoice;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Lançamento na fatura: uma parcela de uma compra.
 */
@Entity
@Table(name = "invoice_items")
public class InvoiceItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id")
    private Invoice invoice;

    @Column(nullable = false)
    private UUID purchaseId;

    @Column(nullable = false, length = 100)
    private String description;

    @Column(nullable = false)
    private int installmentNumber;

    @Column(nullable = false)
    private int totalInstallments;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    protected InvoiceItem() {
        // exigido pelo JPA
    }

    InvoiceItem(Invoice invoice, UUID purchaseId, String description, int installmentNumber,
            int totalInstallments, BigDecimal amount) {
        this.id = UUID.randomUUID();
        this.invoice = invoice;
        this.purchaseId = purchaseId;
        this.description = description;
        this.installmentNumber = installmentNumber;
        this.totalInstallments = totalInstallments;
        this.amount = amount;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPurchaseId() {
        return purchaseId;
    }

    public String getDescription() {
        return description;
    }

    public int getInstallmentNumber() {
        return installmentNumber;
    }

    public int getTotalInstallments() {
        return totalInstallments;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
