package com.interstudy.card.purchase;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.interstudy.card.creditcard.DeclineReason;

/**
 * Compra no cartão. Compras recusadas também são registradas, como numa autorizadora real.
 */
@Entity
@Table(name = "purchases")
public class Purchase {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID cardId;

    @Column(nullable = false, length = 100)
    private String merchant;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private int installments;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PurchaseStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private DeclineReason declineReason;

    @Column(nullable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected Purchase() {
        // exigido pelo JPA
    }

    private Purchase(UUID cardId, String merchant, BigDecimal amount, int installments, PurchaseStatus status,
            DeclineReason declineReason, Instant now) {
        this.id = UUID.randomUUID();
        this.cardId = cardId;
        this.merchant = merchant;
        this.amount = amount;
        this.installments = installments;
        this.status = status;
        this.declineReason = declineReason;
        this.createdAt = now;
    }

    static Purchase approved(UUID cardId, String merchant, BigDecimal amount, int installments, Instant now) {
        return new Purchase(cardId, merchant, amount, installments, PurchaseStatus.APPROVED, null, now);
    }

    static Purchase declined(UUID cardId, String merchant, BigDecimal amount, int installments,
            DeclineReason reason, Instant now) {
        return new Purchase(cardId, merchant, amount, installments, PurchaseStatus.DECLINED, reason, now);
    }

    /**
     * Divide o valor em parcelas de centavos inteiros; a diferença do arredondamento vai na primeira.
     * Ex.: 100,00 em 3x = 33,34 + 33,33 + 33,33.
     */
    List<BigDecimal> installmentAmounts() {
        BigDecimal base = amount.divide(BigDecimal.valueOf(installments), 2, RoundingMode.DOWN);
        BigDecimal remainder = amount.subtract(base.multiply(BigDecimal.valueOf(installments)));
        List<BigDecimal> amounts = new ArrayList<>(installments);
        amounts.add(base.add(remainder));
        for (int i = 1; i < installments; i++) {
            amounts.add(base);
        }
        return amounts;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCardId() {
        return cardId;
    }

    public String getMerchant() {
        return merchant;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public int getInstallments() {
        return installments;
    }

    public PurchaseStatus getStatus() {
        return status;
    }

    public DeclineReason getDeclineReason() {
        return declineReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
