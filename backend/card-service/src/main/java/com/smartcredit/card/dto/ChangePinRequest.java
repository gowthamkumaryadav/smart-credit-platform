package com.smartcredit.card.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ChangePinRequest {

    @NotBlank(message = "applicationId is required")
    @Size(max = 64, message = "applicationId must not exceed 64 characters")
    private String applicationId;

    @NotBlank(message = "cardNumber is required")
    @Size(max = 32, message = "cardNumber must not exceed 32 characters")
    private String cardNumber;

    @NotBlank(message = "identityDocumentType is required")
    @Size(max = 50, message = "identityDocumentType must not exceed 50 characters")
    private String identityDocumentType;

    @NotBlank(message = "identityDocumentNumber is required")
    @Size(max = 100, message = "identityDocumentNumber must not exceed 100 characters")
    private String identityDocumentNumber;

    @NotBlank(message = "initialPin is required")
    @Pattern(regexp = "^\\d{4}$", message = "initialPin must be exactly 4 numeric digits")
    private String initialPin;

    @NotBlank(message = "newPin is required")
    @Pattern(regexp = "^\\d{4}$", message = "newPin must be exactly 4 numeric digits")
    private String newPin;

    @NotBlank(message = "confirmPin is required")
    @Pattern(regexp = "^\\d{4}$", message = "confirmPin must be exactly 4 numeric digits")
    private String confirmPin;

    public ChangePinRequest() {
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    public String getIdentityDocumentType() {
        return identityDocumentType;
    }

    public void setIdentityDocumentType(String identityDocumentType) {
        this.identityDocumentType = identityDocumentType;
    }

    public String getIdentityDocumentNumber() {
        return identityDocumentNumber;
    }

    public void setIdentityDocumentNumber(String identityDocumentNumber) {
        this.identityDocumentNumber = identityDocumentNumber;
    }

    public String getInitialPin() {
        return initialPin;
    }

    public void setInitialPin(String initialPin) {
        this.initialPin = initialPin;
    }

    public String getNewPin() {
        return newPin;
    }

    public void setNewPin(String newPin) {
        this.newPin = newPin;
    }

    public String getConfirmPin() {
        return confirmPin;
    }

    public void setConfirmPin(String confirmPin) {
        this.confirmPin = confirmPin;
    }
}
