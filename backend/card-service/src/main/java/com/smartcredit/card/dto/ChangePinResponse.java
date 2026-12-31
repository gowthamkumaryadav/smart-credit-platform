package com.smartcredit.card.dto;

import java.util.UUID;

public class ChangePinResponse {

    private String applicationId;
    private UUID cardId;
    private String maskedCardNumber;
    private boolean pinChanged;
    private String message;

    public ChangePinResponse() {
    }

    public ChangePinResponse(
            String applicationId,
            UUID cardId,
            String maskedCardNumber,
            boolean pinChanged,
            String message) {
        this.applicationId = applicationId;
        this.cardId = cardId;
        this.maskedCardNumber = maskedCardNumber;
        this.pinChanged = pinChanged;
        this.message = message;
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

    public boolean isPinChanged() {
        return pinChanged;
    }

    public String getMessage() {
        return message;
    }
}
