package com.smartcredit.card.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class GenerateVirtualCardRequest {

    @NotBlank(message = "customerId is required")
    @Size(max = 64, message = "customerId must not exceed 64 characters")
    private String customerId;

    @NotBlank(message = "applicationId is required")
    @Size(max = 64, message = "applicationId must not exceed 64 characters")
    private String applicationId;

    @NotBlank(message = "cardHolderName is required")
    @Size(max = 150, message = "cardHolderName must not exceed 150 characters")
    private String cardHolderName;

    @NotNull(message = "creditLimit is required")
    @DecimalMin(value = "0.01", message = "creditLimit must be greater than zero")
    private BigDecimal creditLimit;

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getCardHolderName() {
        return cardHolderName;
    }

    public void setCardHolderName(String cardHolderName) {
        this.cardHolderName = cardHolderName;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }
}
