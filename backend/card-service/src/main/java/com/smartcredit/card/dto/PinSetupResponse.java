package com.smartcredit.card.dto;

import com.smartcredit.card.model.CardStatus;

import java.util.UUID;

/**
 * Safe response DTO returned after PIN setup. Intentionally omits PIN and PIN hash.
 */
public record PinSetupResponse(
        UUID cardId,
        String maskedCardNumber,
        CardStatus cardStatus,
        boolean pinSet,
        String message
) {
}
