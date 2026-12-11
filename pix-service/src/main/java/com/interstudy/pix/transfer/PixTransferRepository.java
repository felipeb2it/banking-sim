package com.interstudy.pix.transfer;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface PixTransferRepository extends JpaRepository<PixTransfer, UUID> {

    Optional<PixTransfer> findByIdempotencyKey(String idempotencyKey);

    Page<PixTransfer> findByPayerAccountIdOrPayeeAccountId(UUID payerAccountId, UUID payeeAccountId,
            Pageable pageable);
}
