package com.bankingsim.card.creditcard;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface CreditCardRepository extends JpaRepository<CreditCard, UUID> {

    List<CreditCard> findByAccountIdOrderByCreatedAt(UUID accountId);

    /**
     * Pessimistic lock: simultaneous purchases and payments on the same card are serialized,
     * preventing two concurrent limit debits from exceeding the available limit.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CreditCard c where c.id = :id")
    Optional<CreditCard> findByIdForUpdate(UUID id);
}
