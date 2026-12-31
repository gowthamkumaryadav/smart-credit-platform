package com.smartcredit.card.dto;

import com.smartcredit.card.model.CardStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Safe card status DTO for GET /api/cards/application/{applicationId}.
 * Never exposes full card numbers, plaintext PINs, or cryptographic hashes.
 */
public class ApplicationCardStatusResponse {

    private String applicationId;
    private UUID cardId;
    private String maskedCardNumber;
    private CardStatus cardStatus;
    private BigDecimal creditLimit;
    private boolean pinChanged;

    public ApplicationCardStatusResponse() {
    }

    public ApplicationCardStatusResponse(
            String applicationId,
            UUID cardId,
            String maskedCardNumber,
            CardStatus cardStatus,
            BigDecimal creditLimit,
            boolean pinChanged) {
        this.applicationId = applicationId;
        this.cardId = cardId;
        this.maskedCardNumber = maskedCardNumber;
        this.cardStatus = cardStatus;
        this.creditLimit = creditLimit;
        this.pinChanged = pinChanged;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public UUID getCardId() {
        return cardId;
    }

    public String getMaskedCardNumber() {
        return maskedCardNumber;
    }

    public CardStatus getCardStatus() {
        return cardStatus;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public boolean isPinChanged() {
        return pinChanged;
    }
}
