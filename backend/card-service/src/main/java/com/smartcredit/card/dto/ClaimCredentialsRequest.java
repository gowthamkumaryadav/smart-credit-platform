package com.smartcredit.card.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ClaimCredentialsRequest {

    @NotBlank(message = "applicationId is required")
    @Size(max = 64, message = "applicationId must not exceed 64 characters")
    private String applicationId;

    @NotBlank(message = "identityDocumentType is required")
    @Size(max = 50, message = "identityDocumentType must not exceed 50 characters")
    private String identityDocumentType;

    @NotBlank(message = "identityDocumentNumber is required")
    @Size(max = 100, message = "identityDocumentNumber must not exceed 100 characters")
    private String identityDocumentNumber;

    public ClaimCredentialsRequest() {
    }

    public ClaimCredentialsRequest(String applicationId, String identityDocumentType, String identityDocumentNumber) {
        this.applicationId = applicationId;
        this.identityDocumentType = identityDocumentType;
        this.identityDocumentNumber = identityDocumentNumber;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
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
}
