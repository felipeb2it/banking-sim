package com.bankingsim.pix.charge;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.bankingsim.pix.key.PixKey;

/**
 * Pix charge (the equivalent of a dynamic QR Code): the receiver sets the amount and the expiration,
 * and the payer pays it using the txid.
 */
@Entity
@Table(name = "pix_charges")
public class PixCharge {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 35)
    private String txid;

    @Column(nullable = false, length = 77)
    private String receiverKey;

    @Column(nullable = false)
    private UUID receiverAccountId;

    @Column(nullable = false, length = 120)
    private String receiverName;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 140)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PixChargeStatus status;

    @Column(nullable = false)
    private Instant expiresAt;

    private UUID transferId;

    private Instant paidAt;

    @Column(nullable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected PixCharge() {
        // required by JPA
    }

    PixCharge(PixKey receiverKey, BigDecimal amount, String description, Duration expiresIn, Instant now) {
        this.id = UUID.randomUUID();
        this.txid = id.toString().replace("-", "");
        this.receiverKey = receiverKey.getKeyValue();
        this.receiverAccountId = receiverKey.getAccountId();
        this.receiverName = receiverKey.getOwnerName();
        this.amount = amount;
        this.description = description;
        this.status = PixChargeStatus.ACTIVE;
        this.expiresAt = now.plus(expiresIn);
        this.createdAt = now;
    }

    public PixChargeStatus statusAt(Instant now) {
        return status == PixChargeStatus.ACTIVE && !now.isBefore(expiresAt) ? PixChargeStatus.EXPIRED : status;
    }

    void startPayment(Instant now) {
        switch (statusAt(now)) {
            case ACTIVE -> status = PixChargeStatus.PROCESSING;
            case PROCESSING -> throw new PixChargeRuleException("CHARGE_PAYMENT_IN_PROGRESS",
                    "A payment for this charge is already in progress");
            case PAID -> throw new PixChargeRuleException("CHARGE_ALREADY_PAID", "Charge already paid");
            case EXPIRED -> throw new PixChargeRuleException("CHARGE_EXPIRED", "Charge expired");
        }
    }

    void markPaid(UUID transferId, Instant now) {
        this.status = PixChargeStatus.PAID;
        this.transferId = transferId;
        this.paidAt = now;
    }

    void releasePayment() {
        if (status == PixChargeStatus.PROCESSING) {
            status = PixChargeStatus.ACTIVE;
        }
    }

    public UUID getId() {
        return id;
    }

    public String getTxid() {
        return txid;
    }

    public String getReceiverKey() {
        return receiverKey;
    }

    public UUID getReceiverAccountId() {
        return receiverAccountId;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public UUID getTransferId() {
        return transferId;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
