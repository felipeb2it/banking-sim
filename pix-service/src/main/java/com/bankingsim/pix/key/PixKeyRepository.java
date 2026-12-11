package com.bankingsim.pix.key;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PixKeyRepository extends JpaRepository<PixKey, UUID> {

    Optional<PixKey> findByKeyValue(String keyValue);

    boolean existsByKeyValue(String keyValue);

    long countByAccountId(UUID accountId);

    List<PixKey> findByAccountIdOrderByCreatedAt(UUID accountId);
}
