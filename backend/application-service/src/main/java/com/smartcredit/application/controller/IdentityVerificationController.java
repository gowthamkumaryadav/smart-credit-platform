package com.smartcredit.application.controller;

import com.smartcredit.application.dto.IdentityVerificationRequest;
import com.smartcredit.application.dto.IdentityVerificationResponse;
import com.smartcredit.application.service.IdentityVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal API for downstream microservices (e.g., Card Service) to verify
 * customer identity details without exposing stored document numbers.
 */
@RestController
@RequestMapping("/internal/customers")
@RequiredArgsConstructor
public class IdentityVerificationController {

    private final IdentityVerificationService identityVerificationService;

    @PostMapping("/verify")
    public ResponseEntity<IdentityVerificationResponse> verifyCustomer(
            @Valid @RequestBody IdentityVerificationRequest request
    ) {
        return ResponseEntity.ok(identityVerificationService.verifyCustomer(request));
    }
}
