package com.interstudy.card.creditcard;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.interstudy.card.account.AccountGateway;
import com.interstudy.card.account.AccountView;

@Service
public class CreditCardService {

    private static final int VALIDITY_YEARS = 5;

    private final CreditCardRepository cards;
    private final AccountGateway accounts;
    private final Clock clock;

    CreditCardService(CreditCardRepository cards, AccountGateway accounts, Clock clock) {
        this.cards = cards;
        this.accounts = accounts;
        this.clock = clock;
    }

    @Transactional
    public IssuedCard issue(UUID accountId, CardBrand brand, BigDecimal creditLimit, int dueDay) {
        AccountView account = accounts.get(accountId);
        String number = brand.generateNumber();
        CreditCard card = new CreditCard(accountId, account.holderName(), brand, number,
                YearMonth.now(clock).plusYears(VALIDITY_YEARS), creditLimit, dueDay, clock.instant());
        return new IssuedCard(cards.save(card), number);
    }

    @Transactional(readOnly = true)
    public CreditCard get(UUID cardId) {
        return cards.findById(cardId).orElseThrow(() -> new CreditCardNotFoundException(cardId));
    }

    /**
     * Carrega o cartão com lock pessimista. Deve ser chamado dentro de uma transação existente.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public CreditCard getForUpdate(UUID cardId) {
        return cards.findByIdForUpdate(cardId).orElseThrow(() -> new CreditCardNotFoundException(cardId));
    }

    @Transactional(readOnly = true)
    public List<CreditCard> listByAccount(UUID accountId) {
        return cards.findByAccountIdOrderByCreatedAt(accountId);
    }

    @Transactional
    public CreditCard block(UUID cardId) {
        CreditCard card = getForUpdate(cardId);
        card.block();
        return card;
    }

    @Transactional
    public CreditCard unblock(UUID cardId) {
        CreditCard card = getForUpdate(cardId);
        card.unblock();
        return card;
    }
}
