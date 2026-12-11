package com.bankingsim.card.creditcard;

/**
 * Issuance result: the card and the full number, which is not persisted.
 */
public record IssuedCard(CreditCard card, String number) {
}
