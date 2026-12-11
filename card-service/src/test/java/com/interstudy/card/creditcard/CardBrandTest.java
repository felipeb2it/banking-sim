package com.interstudy.card.creditcard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class CardBrandTest {

    @RepeatedTest(20)
    void generatesValidVisaNumbers() {
        String number = CardBrand.VISA.generateNumber();

        assertThat(number).hasSize(16).startsWith("4").containsOnlyDigits();
        assertThat(Luhn.isValid(number)).isTrue();
    }

    @RepeatedTest(20)
    void generatesValidMastercardNumbers() {
        String number = CardBrand.MASTERCARD.generateNumber();

        assertThat(number).hasSize(16).matches("5[1-5]\\d{14}");
        assertThat(Luhn.isValid(number)).isTrue();
    }

    @Test
    void luhnDetectsTypingErrors() {
        assertThat(Luhn.isValid("4111111111111111")).isTrue();
        assertThat(Luhn.isValid("4111111111111112")).isFalse();
    }
}
