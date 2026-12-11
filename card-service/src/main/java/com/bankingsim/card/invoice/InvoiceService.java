package com.bankingsim.card.invoice;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.bankingsim.card.account.AccountGateway;
import com.bankingsim.card.creditcard.BillingCycle;
import com.bankingsim.card.creditcard.CreditCard;
import com.bankingsim.card.creditcard.CreditCardService;

@Service
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final CreditCardService cardService;
    private final AccountGateway accounts;
    private final TransactionTemplate transaction;
    private final Clock clock;

    InvoiceService(InvoiceRepository invoices, CreditCardService cardService, AccountGateway accounts,
            TransactionTemplate transaction, Clock clock) {
        this.invoices = invoices;
        this.cardService = cardService;
        this.accounts = accounts;
        this.transaction = transaction;
        this.clock = clock;
    }

    /**
     * Posts each installment to a monthly invoice, starting from the invoice open on the purchase date.
     * Invoices that have already closed (including manually) are skipped.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void addInstallments(CreditCard card, UUID purchaseId, String description,
            List<BigDecimal> installmentAmounts, LocalDate purchaseDate) {
        BillingCycle cycle = card.billingCycle();
        YearMonth month = cycle.referenceMonthFor(purchaseDate);
        for (int i = 0; i < installmentAmounts.size(); i++) {
            Invoice invoice = firstOpenInvoiceFrom(card.getId(), month, cycle);
            invoice.addItem(purchaseId, description, i + 1, installmentAmounts.size(), installmentAmounts.get(i));
            month = invoice.getReferenceMonth().plusMonths(1);
        }
    }

    private Invoice firstOpenInvoiceFrom(UUID cardId, YearMonth month, BillingCycle cycle) {
        YearMonth candidate = month;
        while (true) {
            var existing = invoices.findByCardIdAndReferenceMonth(cardId, candidate);
            if (existing.isEmpty()) {
                return invoices.save(new Invoice(cardId, candidate, cycle, clock.instant()));
            }
            if (existing.get().isOpen()) {
                return existing.get();
            }
            candidate = candidate.plusMonths(1);
        }
    }

    @Transactional(readOnly = true)
    public List<Invoice> list(UUID cardId) {
        cardService.get(cardId);
        return invoices.findByCardIdOrderByReferenceMonth(cardId);
    }

    @Transactional(readOnly = true)
    public Invoice get(UUID cardId, UUID invoiceId) {
        return findWithItems(cardId, invoiceId);
    }

    /**
     * Closes the invoice before its closing date. Useful to simulate the cycle without waiting for the calendar.
     */
    @Transactional
    public Invoice close(UUID cardId, UUID invoiceId) {
        Invoice invoice = findWithItems(cardId, invoiceId);
        invoice.close();
        return invoice;
    }

    /**
     * Closes open invoices whose closing date has arrived. Called daily by {@link InvoiceClosingJob}.
     */
    @Transactional
    public int closeDueInvoices(LocalDate today) {
        List<Invoice> due = invoices.findByStatusAndClosingDateLessThanEqual(InvoiceStatus.OPEN, today);
        due.forEach(Invoice::close);
        return due.size();
    }

    /**
     * Pays a closed invoice by debiting the checking account and releases the amount back to the card limit.
     * The debit happens outside a database transaction (it is an HTTP call) and is idempotent by the
     * reference "invoice-{id}", so retrying the payment after a failure does not debit twice.
     */
    public Invoice pay(UUID cardId, UUID invoiceId) {
        Invoice invoice = transaction.execute(status -> {
            Invoice found = findWithItems(cardId, invoiceId);
            found.ensurePayable();
            return found;
        });
        CreditCard card = cardService.get(cardId);

        if (invoice.getTotalAmount().signum() > 0) {
            accounts.debit(card.getAccountId(), invoice.getTotalAmount(),
                    "Invoice for card ending in %s (%s)".formatted(card.getLastFourDigits(), invoice.getReferenceMonth()),
                    "invoice-" + invoiceId);
        }

        transaction.executeWithoutResult(status -> {
            Invoice current = findWithItems(cardId, invoiceId);
            if (current.getStatus() == InvoiceStatus.PAID) {
                return; // a concurrent payment already completed; the debit was applied only once
            }
            current.markPaid(clock.instant());
            cardService.getForUpdate(cardId).releaseLimit(current.getTotalAmount());
        });
        return get(cardId, invoiceId);
    }

    private Invoice findWithItems(UUID cardId, UUID invoiceId) {
        return invoices.findWithItemsByIdAndCardId(invoiceId, cardId)
                .orElseThrow(() -> new InvoiceNotFoundException(invoiceId));
    }
}
