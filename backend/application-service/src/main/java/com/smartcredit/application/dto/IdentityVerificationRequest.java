package com.smartcredit.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IdentityVerificationRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    @NotBlank(message = "Identity document type is required")
    @Size(max = 50, message = "Identity document type must not exceed 50 characters")
    private String identityDocumentType;

    @NotBlank(message = "Identity document number is required")
    @Size(max = 100, message = "Identity document number must not exceed 100 characters")
    private String identityDocumentNumber;
}
