package com.interstudy.card.creditcard;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Cartão de crédito vinculado a uma conta corrente.
 * Guarda só os 4 últimos dígitos: o número completo é exibido uma única vez, na emissão.
 */
@Entity
@Table(name = "credit_cards")
public class CreditCard {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false, length = 120)
    private String holderName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardBrand brand;

    @Column(nullable = false, length = 4)
    private String lastFourDigits;

    @Column(nullable = false, length = 7)
    private YearMonth expiration;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal creditLimit;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal availableLimit;

    @Column(nullable = false)
    private int dueDay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CardStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected CreditCard() {
        // exigido pelo JPA
    }

    CreditCard(UUID accountId, String holderName, CardBrand brand, String number, YearMonth expiration,
            BigDecimal creditLimit, int dueDay, Instant now) {
        this.id = UUID.randomUUID();
        this.accountId = accountId;
        this.holderName = holderName;
        this.brand = brand;
        this.lastFourDigits = number.substring(number.length() - 4);
        this.expiration = expiration;
        this.creditLimit = creditLimit;
        this.availableLimit = creditLimit;
        this.dueDay = dueDay;
        this.status = CardStatus.ACTIVE;
        this.createdAt = now;
    }

    /**
     * Verifica se uma compra pode ser autorizada, sem alterar o cartão.
     */
    public Optional<DeclineReason> checkAuthorization(BigDecimal amount) {
        if (status != CardStatus.ACTIVE) {
            return Optional.of(DeclineReason.CARD_BLOCKED);
        }
        if (availableLimit.compareTo(amount) < 0) {
            return Optional.of(DeclineReason.INSUFFICIENT_LIMIT);
        }
        return Optional.empty();
    }

    public void reserveLimit(BigDecimal amount) {
        checkAuthorization(amount).ifPresent(reason -> {
            throw new IllegalStateException("Compra não autorizada: " + reason);
        });
        availableLimit = availableLimit.subtract(amount);
    }

    public void releaseLimit(BigDecimal amount) {
        availableLimit = availableLimit.add(amount).min(creditLimit);
    }

    void block() {
        status = CardStatus.BLOCKED;
    }

    void unblock() {
        status = CardStatus.ACTIVE;
    }

    public BillingCycle billingCycle() {
        return new BillingCycle(dueDay);
    }

    public String maskedNumber() {
        return "**** **** **** " + lastFourDigits;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getHolderName() {
        return holderName;
    }

    public CardBrand getBrand() {
        return brand;
    }

    public String getLastFourDigits() {
        return lastFourDigits;
    }

    public YearMonth getExpiration() {
        return expiration;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public BigDecimal getAvailableLimit() {
        return availableLimit;
    }

    public int getDueDay() {
        return dueDay;
    }

    public CardStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
