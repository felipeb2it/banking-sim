package com.bankingsim.pix.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Pix transfer between two accounts, identified by the endToEndId (Central Bank format).
 */
@Entity
@Table(name = "pix_transfers")
public class PixTransfer {

    /** Fictitious ISPB (bank identifier) of our bank, used to build the endToEndId. */
    static final String ISPB = "99999999";

    private static final DateTimeFormatter E2E_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMddHHmm").withZone(ZoneOffset.UTC);
    private static final String ALPHANUMERIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 32)
    private String endToEndId;

    @Column(unique = true, length = 64)
    private String idempotencyKey;

    @Column(nullable = false)
    private UUID payerAccountId;

    @Column(nullable = false, length = 120)
    private String payerName;

    @Column(nullable = false)
    private UUID payeeAccountId;

    @Column(nullable = false, length = 120)
    private String payeeName;

    @Column(nullable = false, length = 77)
    private String payeeKey;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 140)
    private String description;

    private UUID chargeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PixTransferStatus status;

    @Column(length = 64)
    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant finishedAt;

    @Version
    private Long version;

    protected PixTransfer() {
        // required by JPA
    }

    PixTransfer(TransferCommand command, String payerName, UUID payeeAccountId, String payeeName, Instant now) {
        this.id = UUID.randomUUID();
        this.endToEndId = newEndToEndId(now);
        this.idempotencyKey = command.idempotencyKey();
        this.payerAccountId = command.payerAccountId();
        this.payerName = payerName;
        this.payeeAccountId = payeeAccountId;
        this.payeeName = payeeName;
        this.payeeKey = command.payeeKey();
        this.amount = command.amount();
        this.description = command.description();
        this.chargeId = command.chargeId();
        this.status = PixTransferStatus.PENDING;
        this.createdAt = now;
    }

    /**
     * endToEndId: "E" + ISPB (8) + UTC date/time yyyyMMddHHmm (12) + alphanumeric sequence (11) = 32 characters.
     */
    private static String newEndToEndId(Instant now) {
        var random = ThreadLocalRandom.current();
        var suffix = new StringBuilder(11);
        for (int i = 0; i < 11; i++) {
            suffix.append(ALPHANUMERIC.charAt(random.nextInt(ALPHANUMERIC.length())));
        }
        return "E" + ISPB + E2E_TIMESTAMP.format(now) + suffix;
    }

    void complete(Instant now) {
        requirePending();
        this.status = PixTransferStatus.COMPLETED;
        this.finishedAt = now;
    }

    void fail(String reason, Instant now) {
        requirePending();
        this.status = PixTransferStatus.FAILED;
        this.failureReason = reason;
        this.finishedAt = now;
    }

    private void requirePending() {
        if (status != PixTransferStatus.PENDING) {
            throw new IllegalStateException("Transfer %s already finished with status %s".formatted(id, status));
        }
    }

    boolean matches(TransferCommand command) {
        return payerAccountId.equals(command.payerAccountId())
                && payeeKey.equals(command.payeeKey())
                && amount.compareTo(command.amount()) == 0;
    }

    public boolean isPending() {
        return status == PixTransferStatus.PENDING;
    }

    public boolean isCompleted() {
        return status == PixTransferStatus.COMPLETED;
    }

    public UUID getId() {
        return id;
    }

    public String getEndToEndId() {
        return endToEndId;
    }

    public UUID getPayerAccountId() {
        return payerAccountId;
    }

    public String getPayerName() {
        return payerName;
    }

    public UUID getPayeeAccountId() {
        return payeeAccountId;
    }

    public String getPayeeName() {
        return payeeName;
    }

    public String getPayeeKey() {
        return payeeKey;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public UUID getChargeId() {
        return chargeId;
    }

    public PixTransferStatus getStatus() {
        return status;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
