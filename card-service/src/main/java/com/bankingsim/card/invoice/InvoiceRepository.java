package com.bankingsim.card.invoice;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByCardIdAndReferenceMonth(UUID cardId, YearMonth referenceMonth);

    List<Invoice> findByCardIdOrderByReferenceMonth(UUID cardId);

    @EntityGraph(attributePaths = "items")
    Optional<Invoice> findWithItemsByIdAndCardId(UUID id, UUID cardId);

    List<Invoice> findByStatusAndClosingDateLessThanEqual(InvoiceStatus status, LocalDate date);
}
