package com.interstudy.card.creditcard;

/**
 * Resultado da emissão: o cartão e o número completo, que não é persistido.
 */
public record IssuedCard(CreditCard card, String number) {
}
