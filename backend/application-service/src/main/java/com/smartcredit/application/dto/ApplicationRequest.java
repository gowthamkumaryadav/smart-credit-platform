package com.smartcredit.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplicationRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    @NotBlank(message = "Employment status is required")
    @Size(max = 50, message = "Employment status must not exceed 50 characters")
    private String employmentStatus;

    @NotNull(message = "Annual salary is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Annual salary must be greater than zero")
    private BigDecimal annualSalary;

    @NotNull(message = "Existing card count is required")
    @Min(value = 0, message = "Existing card count must be zero or greater")
    private Integer existingCardCount;

    @NotBlank(message = "Identity document type is required")
    @Size(max = 50, message = "Identity document type must not exceed 50 characters")
    private String identityDocumentType;

    @NotBlank(message = "Identity document number is required")
    @Size(max = 100, message = "Identity document number must not exceed 100 characters")
    private String identityDocumentNumber;
}
