package com.bankingsim.account;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Checking account. The balance only changes through {@link #debit} and {@link #credit},
 * and each movement creates an {@link AccountEntry} (statement line).
 */
@Entity
@Table(name = "accounts")
public class Account {

    public static final String DEFAULT_AGENCY = "0001";

    @Id
    private UUID id;

    @Column(nullable = false, length = 4)
    private String agency;

    @Column(nullable = false, unique = true, length = 10)
    private String number;

    @Column(nullable = false, length = 120)
    private String holderName;

    @Column(nullable = false, unique = true, length = 11)
    private String holderDocument;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected Account() {
        // required by JPA
    }

    private Account(String number, String holderName, String holderDocument, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.agency = DEFAULT_AGENCY;
        this.number = number;
        this.holderName = holderName;
        this.holderDocument = holderDocument;
        this.balance = BigDecimal.ZERO.setScale(2);
        this.createdAt = createdAt;
    }

    public static Account open(String number, String holderName, String holderDocument, Instant now) {
        return new Account(number, holderName, holderDocument, now);
    }

    AccountEntry debit(BigDecimal amount, String description, String referenceId, Instant now) {
        requirePositive(amount);
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException(id, amount);
        }
        balance = balance.subtract(amount);
        return new AccountEntry(this, EntryType.DEBIT, amount, description, referenceId, now);
    }

    AccountEntry credit(BigDecimal amount, String description, String referenceId, Instant now) {
        requirePositive(amount);
        balance = balance.add(amount);
        return new AccountEntry(this, EntryType.CREDIT, amount, description, referenceId, now);
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("The movement amount must be positive");
        }
    }

    public UUID getId() {
        return id;
    }

    public String getAgency() {
        return agency;
    }

    public String getNumber() {
        return number;
    }

    public String getHolderName() {
        return holderName;
    }

    public String getHolderDocument() {
        return holderDocument;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
