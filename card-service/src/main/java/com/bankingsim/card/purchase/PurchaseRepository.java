package com.bankingsim.card.purchase;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface PurchaseRepository extends JpaRepository<Purchase, UUID> {

    Page<Purchase> findByCardId(UUID cardId, Pageable pageable);
}
