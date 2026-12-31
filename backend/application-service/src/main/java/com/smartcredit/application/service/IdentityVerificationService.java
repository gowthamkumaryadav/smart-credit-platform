package com.smartcredit.application.service;

import com.smartcredit.application.dto.IdentityVerificationRequest;
import com.smartcredit.application.dto.IdentityVerificationResponse;
import com.smartcredit.application.entity.Customer;
import com.smartcredit.application.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class IdentityVerificationService {

    private static final String VERIFIED_MESSAGE = "Customer identity verified successfully";
    private static final String NOT_VERIFIED_MESSAGE = "Customer identity could not be verified";

    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public IdentityVerificationResponse verifyCustomer(IdentityVerificationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String normalizedDocumentType = request.getIdentityDocumentType().trim().toUpperCase(Locale.ROOT);
        String normalizedDocumentNumber = request.getIdentityDocumentNumber().trim();

        Optional<Customer> customerOpt = customerRepository.findByEmailIgnoreCase(normalizedEmail);
        if (customerOpt.isEmpty()) {
            log.info("Identity verification failed: no matching customer record found");
            return unverifiedResponse();
        }

        Customer customer = customerOpt.get();
        boolean documentTypeMatches = customer.getIdentityDocumentType() != null
                && customer.getIdentityDocumentType().trim().equalsIgnoreCase(normalizedDocumentType);
        boolean documentNumberMatches = customer.getIdentityDocumentNumber() != null
                && constantTimeEquals(customer.getIdentityDocumentNumber().trim(), normalizedDocumentNumber);

        if (documentTypeMatches && documentNumberMatches) {
            log.info("Identity verification succeeded for customerId={}", customer.getId());
            return IdentityVerificationResponse.builder()
                    .verified(true)
                    .customerId(customer.getId())
                    .message(VERIFIED_MESSAGE)
                    .build();
        }

        log.info("Identity verification failed for customerId={}", customer.getId());
        return unverifiedResponse();
    }

    private IdentityVerificationResponse unverifiedResponse() {
        return IdentityVerificationResponse.builder()
                .verified(false)
                .customerId(null)
                .message(NOT_VERIFIED_MESSAGE)
                .build();
    }

    private boolean constantTimeEquals(String stored, String provided) {
        return MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        );
    }
}
