package com.smartcredit.card.dto;

/**
 * One-time credential response returned only during initial verified claim.
 * Never persisted in plaintext and never returned again on subsequent calls.
 */
public class ClaimCredentialsResponse {

    private String applicationId;
    private String cardNumber;
    private String initialPin;
    private String maskedCardNumber;

    public ClaimCredentialsResponse() {
    }

    public ClaimCredentialsResponse(
            String applicationId,
            String cardNumber,
            String initialPin,
            String maskedCardNumber) {
        this.applicationId = applicationId;
        this.cardNumber = cardNumber;
        this.initialPin = initialPin;
        this.maskedCardNumber = maskedCardNumber;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public String getInitialPin() {
        return initialPin;
    }

    public String getMaskedCardNumber() {
        return maskedCardNumber;
    }
}
