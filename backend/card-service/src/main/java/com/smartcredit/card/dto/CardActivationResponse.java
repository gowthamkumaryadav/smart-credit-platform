package com.smartcredit.card.dto;

import com.smartcredit.card.model.CardStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Safe response DTO returned after virtual card activation. Intentionally omits PIN and PIN hash.
 */
public record CardActivationResponse(
        UUID cardId,
        String maskedCardNumber,
        CardStatus cardStatus,
        Instant activatedAt,
        String message
) {
}
