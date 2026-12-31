package com.smartcredit.application.service;

import com.smartcredit.application.dto.ApplicationRequest;
import com.smartcredit.application.dto.ApplicationResponse;
import com.smartcredit.application.entity.CreditApplication;
import com.smartcredit.application.entity.Customer;
import com.smartcredit.application.exception.CustomerIdentityConflictException;
import com.smartcredit.application.repository.CreditApplicationRepository;
import com.smartcredit.application.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationService {

    private static final String INITIAL_STATUS = "PROCESSING";
    private static final int MAX_ID_GENERATION_ATTEMPTS = 5;

    private final CustomerRepository customerRepository;
    private final CreditApplicationRepository creditApplicationRepository;

    @Transactional
    public ApplicationResponse submitApplication(ApplicationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String normalizedDocumentType = request.getIdentityDocumentType().trim().toUpperCase(Locale.ROOT);
        String normalizedDocumentNumber = request.getIdentityDocumentNumber().trim();

        Customer customer = resolveOrCreateCustomer(
                request,
                normalizedEmail,
                normalizedDocumentType,
                normalizedDocumentNumber
        );

        String applicationId = generateUniqueApplicationId();

        CreditApplication application = CreditApplication.builder()
                .applicationId(applicationId)
                .customer(customer)
                .status(INITIAL_STATUS)
                .build();

        CreditApplication savedApplication = creditApplicationRepository.save(application);

        log.info(
                "Submitted applicationId={} for customerId={} with status={}",
                savedApplication.getApplicationId(),
                customer.getId(),
                savedApplication.getStatus()
        );

        return ApplicationResponse.builder()
                .applicationId(savedApplication.getApplicationId())
                .status(savedApplication.getStatus())
                .message("Application submitted successfully")
                .build();
    }

    private Customer resolveOrCreateCustomer(
            ApplicationRequest request,
            String normalizedEmail,
            String normalizedDocumentType,
            String normalizedDocumentNumber
    ) {
        Optional<Customer> existingOptional = customerRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existingOptional.isPresent()) {
            Customer existing = existingOptional.get();
            boolean documentTypeMatches = existing.getIdentityDocumentType() != null
                    && existing.getIdentityDocumentType().trim().equalsIgnoreCase(normalizedDocumentType);
            boolean documentNumberMatches = existing.getIdentityDocumentNumber() != null
                    && existing.getIdentityDocumentNumber().trim().equals(normalizedDocumentNumber);

            if (!documentTypeMatches || !documentNumberMatches) {
                log.warn("Identity conflict detected during application submission for customerId={}", existing.getId());
                throw new CustomerIdentityConflictException(
                        "A customer with this email already exists, but the provided identity document details do not match."
                );
            }
            return existing;
        }

        Customer newCustomer = Customer.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(normalizedEmail)
                .employmentStatus(request.getEmploymentStatus().trim().toUpperCase(Locale.ROOT))
                .annualSalary(request.getAnnualSalary())
                .existingCardCount(request.getExistingCardCount())
                .identityDocumentType(normalizedDocumentType)
                .identityDocumentNumber(normalizedDocumentNumber)
                .build();

        return customerRepository.save(newCustomer);
    }

    private String generateUniqueApplicationId() {
        for (int attempt = 0; attempt < MAX_ID_GENERATION_ATTEMPTS; attempt++) {
            String candidate = "APP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
            if (!creditApplicationRepository.existsByApplicationId(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique application ID after multiple attempts");
    }
}
