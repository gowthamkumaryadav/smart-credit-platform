package com.smartcredit.card;

import com.smartcredit.card.service.CardNumberGenerator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardNumberGeneratorTest {

    private final CardNumberGenerator generator = new CardNumberGenerator();

    @Test
    void generateFictionalCardNumber_usesFictionalBinAndPassesLuhn() {
        String cardNumber = generator.generateFictionalCardNumber();
        assertEquals(16, cardNumber.length());
        assertTrue(cardNumber.startsWith(CardNumberGenerator.FICTIONAL_BIN_PREFIX));
        assertTrue(generator.isValidLuhn(cardNumber));
    }

    @Test
    void generateFictionalCardNumber_producesUniqueValues() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            generated.add(generator.generateFictionalCardNumber());
        }
        assertEquals(50, generated.size());
    }

    @Test
    void isValidLuhn_rejectsInvalidInputs() {
        assertFalse(generator.isValidLuhn("4000000000000001"));
        assertFalse(generator.isValidLuhn("invalid"));
        assertFalse(generator.isValidLuhn(null));
    }

    @Test
    void maskCardNumber_masksFirstTwelveDigits() {
        assertEquals("XXXX-XXXX-XXXX-7890", generator.maskCardNumber("4000001234567890"));
    }

    @Test
    void calculateExpiryDate_returnsEndOfMonthYearsAhead() {
        LocalDate expected = YearMonth.now().plusYears(4).atEndOfMonth();
        assertEquals(expected, generator.calculateExpiryDate(4));
    }
}
