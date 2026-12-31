package com.smartcredit.card.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentityVerificationResponse {

    private boolean verified;
    private Long customerId;
    private String message;

    public IdentityVerificationResponse() {
    }

    public IdentityVerificationResponse(boolean verified, Long customerId, String message) {
        this.verified = verified;
        this.customerId = customerId;
        this.message = message;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
