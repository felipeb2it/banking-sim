package com.bankingsim.card.purchase;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bankingsim.card.creditcard.CreditCard;
import com.bankingsim.card.creditcard.CreditCardService;
import com.bankingsim.card.creditcard.DeclineReason;
import com.bankingsim.card.invoice.InvoiceService;

@Service
public class PurchaseService {

    private final PurchaseRepository purchases;
    private final CreditCardService cardService;
    private final InvoiceService invoiceService;
    private final Clock clock;

    PurchaseService(PurchaseRepository purchases, CreditCardService cardService, InvoiceService invoiceService,
            Clock clock) {
        this.purchases = purchases;
        this.cardService = cardService;
        this.invoiceService = invoiceService;
        this.clock = clock;
    }

    /**
     * Authorizes the purchase: reserves the full amount against the limit and posts the installments to invoices.
     * The limit is released as the invoices are paid.
     */
    @Transactional
    public Purchase authorize(UUID cardId, String merchant, BigDecimal amount, int installments) {
        CreditCard card = cardService.getForUpdate(cardId);

        Optional<DeclineReason> declineReason = card.checkAuthorization(amount);
        if (declineReason.isPresent()) {
            return purchases.save(Purchase.declined(cardId, merchant, amount, installments, declineReason.get(),
                    clock.instant()));
        }

        card.reserveLimit(amount);
        Purchase purchase = purchases.save(Purchase.approved(cardId, merchant, amount, installments,
                clock.instant()));
        invoiceService.addInstallments(card, purchase.getId(), merchant, purchase.installmentAmounts(),
                LocalDate.now(clock));
        return purchase;
    }

    @Transactional(readOnly = true)
    public Page<Purchase> list(UUID cardId, Pageable pageable) {
        cardService.get(cardId);
        return purchases.findByCardId(cardId, pageable);
    }
}
