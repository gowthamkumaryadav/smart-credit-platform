package com.smartcredit.card.dto;

public class IdentityVerificationRequest {

    private String email;
    private String identityDocumentType;
    private String identityDocumentNumber;

    public IdentityVerificationRequest() {
    }

    public IdentityVerificationRequest(String email, String identityDocumentType, String identityDocumentNumber) {
        this.email = email;
        this.identityDocumentType = identityDocumentType;
        this.identityDocumentNumber = identityDocumentNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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
