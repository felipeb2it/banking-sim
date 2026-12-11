package com.interstudy.card.creditcard;

/**
 * Algoritmo de Luhn (módulo 10), usado no dígito verificador de números de cartão.
 */
final class Luhn {

    private Luhn() {
    }

    static int checkDigit(CharSequence payload) {
        return (10 - sum(payload, true) % 10) % 10;
    }

    static boolean isValid(CharSequence number) {
        return sum(number, false) % 10 == 0;
    }

    private static int sum(CharSequence digits, boolean doubleRightmost) {
        int sum = 0;
        boolean doubled = doubleRightmost;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = Character.digit(digits.charAt(i), 10);
            if (doubled) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubled = !doubled;
        }
        return sum;
    }
}
