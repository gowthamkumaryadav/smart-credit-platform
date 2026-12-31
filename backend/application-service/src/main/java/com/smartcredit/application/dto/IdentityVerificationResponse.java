package com.smartcredit.application.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response returned by the internal identity verification endpoint.
 * Intentionally omits customerId when verified is false and never exposes document numbers.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IdentityVerificationResponse {

    private boolean verified;
    private Long customerId;
    private String message;
}
