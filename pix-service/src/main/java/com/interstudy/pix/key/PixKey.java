package com.interstudy.pix.key;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Chave Pix vinculada a uma conta (simula o DICT, o diretório de chaves do Banco Central).
 */
@Entity
@Table(name = "pix_keys")
public class PixKey {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PixKeyType type;

    @Column(nullable = false, unique = true, length = 77)
    private String keyValue;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false, length = 120)
    private String ownerName;

    @Column(nullable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected PixKey() {
        // exigido pelo JPA
    }

    PixKey(PixKeyType type, String keyValue, UUID accountId, String ownerName, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.keyValue = keyValue;
        this.accountId = accountId;
        this.ownerName = ownerName;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public PixKeyType getType() {
        return type;
    }

    public String getKeyValue() {
        return keyValue;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
