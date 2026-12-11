package com.interstudy.card.creditcard;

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
     * Lock pessimista: compras e pagamentos simultâneos no mesmo cartão são serializados,
     * evitando que dois débitos de limite concorrentes ultrapassem o disponível.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CreditCard c where c.id = :id")
    Optional<CreditCard> findByIdForUpdate(UUID id);
}
