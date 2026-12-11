package com.bankingsim.account;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface AccountEntryRepository extends JpaRepository<AccountEntry, UUID> {

    Optional<AccountEntry> findByAccountIdAndTypeAndReferenceId(UUID accountId, EntryType type, String referenceId);

    Page<AccountEntry> findByAccountId(UUID accountId, Pageable pageable);
}
