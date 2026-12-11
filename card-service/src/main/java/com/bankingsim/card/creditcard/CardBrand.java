package com.bankingsim.card.creditcard;

import java.util.concurrent.ThreadLocalRandom;

public enum CardBrand {

    VISA {
        @Override
        String prefix() {
            return "4";
        }
    },

    MASTERCARD {
        @Override
        String prefix() {
            return "5" + ThreadLocalRandom.current().nextInt(1, 6);
        }
    };

    abstract String prefix();

    /**
     * Generates a 16-digit number with the brand prefix and a valid Luhn check digit.
     */
    String generateNumber() {
        var number = new StringBuilder(prefix());
        var random = ThreadLocalRandom.current();
        while (number.length() < 15) {
            number.append(random.nextInt(10));
        }
        return number.append(Luhn.checkDigit(number)).toString();
    }
}
