package com.bankingsim.card.invoice;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.bankingsim.card.creditcard.BillingCycle;

/**
 * Monthly card invoice: OPEN → CLOSED (at closing) → PAID.
 */
@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID cardId;

    @Column(nullable = false, length = 7)
    private YearMonth referenceMonth;

    @Column(nullable = false)
    private LocalDate closingDate;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InvoiceStatus status;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    private Instant paidAt;

    @Column(nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("description, installmentNumber")
    private List<InvoiceItem> items = new ArrayList<>();

    @Version
    private Long version;

    protected Invoice() {
        // required by JPA
    }

    Invoice(UUID cardId, YearMonth referenceMonth, BillingCycle cycle, Instant now) {
        this.id = UUID.randomUUID();
        this.cardId = cardId;
        this.referenceMonth = referenceMonth;
        this.closingDate = cycle.closingDate(referenceMonth);
        this.dueDate = cycle.dueDate(referenceMonth);
        this.status = InvoiceStatus.OPEN;
        this.totalAmount = BigDecimal.ZERO.setScale(2);
        this.createdAt = now;
    }

    void addItem(UUID purchaseId, String description, int installmentNumber, int totalInstallments,
            BigDecimal amount) {
        if (status != InvoiceStatus.OPEN) {
            throw new IllegalStateException("Invoice %s is not open".formatted(id));
        }
        items.add(new InvoiceItem(this, purchaseId, description, installmentNumber, totalInstallments, amount));
        totalAmount = totalAmount.add(amount);
    }

    void close() {
        if (status != InvoiceStatus.OPEN) {
            throw new InvoiceRuleException("INVOICE_NOT_OPEN", "Only open invoices can be closed");
        }
        status = InvoiceStatus.CLOSED;
    }

    void ensurePayable() {
        switch (status) {
            case OPEN -> throw new InvoiceRuleException("INVOICE_NOT_CLOSED",
                    "The invoice is still open; it can be paid after it closes on " + closingDate);
            case PAID -> throw new InvoiceRuleException("INVOICE_ALREADY_PAID", "Invoice already paid");
            case CLOSED -> {
                // can be paid
            }
        }
    }

    void markPaid(Instant now) {
        ensurePayable();
        status = InvoiceStatus.PAID;
        paidAt = now;
    }

    boolean isOpen() {
        return status == InvoiceStatus.OPEN;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCardId() {
        return cardId;
    }

    public YearMonth getReferenceMonth() {
        return referenceMonth;
    }

    public LocalDate getClosingDate() {
        return closingDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<InvoiceItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
