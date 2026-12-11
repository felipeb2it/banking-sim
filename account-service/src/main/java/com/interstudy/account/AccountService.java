package com.interstudy.account;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountService {

    private final AccountRepository accounts;
    private final AccountEntryRepository entries;
    private final Clock clock;

    AccountService(AccountRepository accounts, AccountEntryRepository entries, Clock clock) {
        this.accounts = accounts;
        this.entries = entries;
        this.clock = clock;
    }

    public Account open(String holderName, String holderDocument, BigDecimal initialDeposit) {
        if (accounts.existsByHolderDocument(holderDocument)) {
            throw new DuplicateAccountException();
        }
        Account account = accounts.save(
                Account.open(nextAccountNumber(), holderName.strip(), holderDocument, clock.instant()));
        if (initialDeposit != null && initialDeposit.signum() > 0) {
            entries.save(account.credit(initialDeposit, "Depósito inicial", "opening-" + account.getId(),
                    clock.instant()));
        }
        return account;
    }

    @Transactional(readOnly = true)
    public Account get(UUID accountId) {
        return accounts.findById(accountId).orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    @Transactional(readOnly = true)
    public Page<AccountEntry> entries(UUID accountId, Pageable pageable) {
        if (!accounts.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }
        return entries.findByAccountId(accountId, pageable);
    }

    public AccountEntry debit(UUID accountId, BigDecimal amount, String description, String referenceId) {
        return move(accountId, EntryType.DEBIT, amount, description, referenceId);
    }

    public AccountEntry credit(UUID accountId, BigDecimal amount, String description, String referenceId) {
        return move(accountId, EntryType.CREDIT, amount, description, referenceId);
    }

    /**
     * Aplica uma movimentação de forma idempotente: repetir a mesma operação (mesmo tipo e referenceId)
     * devolve o lançamento original em vez de movimentar o saldo de novo. Isso permite que os outros
     * serviços façam retry com segurança.
     */
    private AccountEntry move(UUID accountId, EntryType type, BigDecimal amount, String description,
            String referenceId) {
        Account account = accounts.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        var existing = entries.findByAccountIdAndTypeAndReferenceId(accountId, type, referenceId);
        if (existing.isPresent()) {
            if (existing.get().getAmount().compareTo(amount) != 0) {
                throw new ReferenceConflictException(referenceId);
            }
            return existing.get();
        }

        AccountEntry entry = switch (type) {
            case DEBIT -> account.debit(amount, description, referenceId, clock.instant());
            case CREDIT -> account.credit(amount, description, referenceId, clock.instant());
        };
        return entries.save(entry);
    }

    private String nextAccountNumber() {
        String number;
        do {
            number = "%08d".formatted(ThreadLocalRandom.current().nextInt(100_000_000));
        } while (accounts.existsByNumber(number));
        return number;
    }
}
