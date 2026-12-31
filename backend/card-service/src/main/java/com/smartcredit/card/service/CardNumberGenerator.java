package com.smartcredit.card.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Generates fictional 16-digit virtual credit card numbers using SecureRandom and the Luhn algorithm.
 * Uses the fictional test BIN prefix 400000; generated values are never real payment credentials.
 */
@Component
public class CardNumberGenerator {

    public static final String FICTIONAL_BIN_PREFIX = "400000";
    private static final int CARD_NUMBER_LENGTH = 16;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateFictionalCardNumber() {
        StringBuilder partial = new StringBuilder(FICTIONAL_BIN_PREFIX);
        while (partial.length() < CARD_NUMBER_LENGTH - 1) {
            partial.append(secureRandom.nextInt(10));
        }
        int checkDigit = calculateLuhnCheckDigit(partial.toString());
        return partial.append(checkDigit).toString();
    }

    public String maskCardNumber(String rawCardNumber) {
        if (rawCardNumber == null || rawCardNumber.length() < 4) {
            throw new IllegalArgumentException("Card number must contain at least 4 digits to mask.");
        }
        String lastFour = rawCardNumber.substring(rawCardNumber.length() - 4);
        return "XXXX-XXXX-XXXX-" + lastFour;
    }

    public LocalDate calculateExpiryDate(int validityYears) {
        return YearMonth.now()
                .plusYears(Math.max(1, validityYears))
                .atEndOfMonth();
    }

    public int calculateLuhnCheckDigit(String numberWithoutCheckDigit) {
        int sum = 0;
        boolean doubleDigit = true;
        for (int i = numberWithoutCheckDigit.length() - 1; i >= 0; i--) {
            int digit = numberWithoutCheckDigit.charAt(i) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return (10 - (sum % 10)) % 10;
    }

    public boolean isValidLuhn(String cardNumber) {
        if (cardNumber == null || !cardNumber.matches("^\\d{13,19}$")) {
            return false;
        }
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = cardNumber.length() - 1; i >= 0; i--) {
            int digit = cardNumber.charAt(i) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
