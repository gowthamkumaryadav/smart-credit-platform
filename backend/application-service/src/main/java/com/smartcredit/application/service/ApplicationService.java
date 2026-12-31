package com.smartcredit.application.service;

import com.smartcredit.application.dto.ApplicationDetailsResponse;
import com.smartcredit.application.dto.ApplicationRequest;
import com.smartcredit.application.dto.ApplicationResponse;
import com.smartcredit.application.entity.CreditApplication;
import com.smartcredit.application.entity.Customer;
import com.smartcredit.application.event.ApplicationSubmittedEvent;
import com.smartcredit.application.event.CardDecisionCompletedEvent;
import com.smartcredit.application.exception.CustomerIdentityConflictException;
import com.smartcredit.application.exception.ResourceNotFoundException;
import com.smartcredit.application.kafka.ApplicationEventProducer;
import com.smartcredit.application.repository.CreditApplicationRepository;
import com.smartcredit.application.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationService {

    private static final String INITIAL_STATUS = "PROCESSING";
    private static final Set<String> VALID_DECISION_STATUSES = Set.of(
            "APPROVED",
            "DOCUMENTS_REQUIRED",
            "REJECTED",
            "FAILED"
    );
    private static final Set<String> TERMINAL_STATUSES = Set.of(
            "APPROVED",
            "REJECTED",
            "FAILED"
    );
    private static final int MAX_ID_GENERATION_ATTEMPTS = 5;

    private final CustomerRepository customerRepository;
    private final CreditApplicationRepository creditApplicationRepository;
    private final ApplicationEventProducer applicationEventProducer;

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

        ApplicationSubmittedEvent event = ApplicationSubmittedEvent.builder()
                .applicationId(savedApplication.getApplicationId())
                .customerId(customer.getId())
                .annualSalary(customer.getAnnualSalary())
                .existingCardCount(customer.getExistingCardCount())
                .eventType(ApplicationSubmittedEvent.EVENT_TYPE)
                .build();

        publishAfterCommit(event);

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

    private void publishAfterCommit(ApplicationSubmittedEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    applicationEventProducer.publishApplicationSubmitted(event);
                }
            });
        } else {
            applicationEventProducer.publishApplicationSubmitted(event);
        }
    }

    @Transactional(readOnly = true)
    public ApplicationDetailsResponse getApplicationById(String applicationId) {
        CreditApplication application = creditApplicationRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found with ID: " + applicationId
                ));

        Customer customer = application.getCustomer();
        return toDetailsResponse(application, customer);
    }

    @Transactional(readOnly = true)
    public List<ApplicationDetailsResponse> getApplicationsByCustomerEmail(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Customer customer = customerRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with email: " + normalizedEmail
                ));

        List<CreditApplication> applications = creditApplicationRepository.findByCustomerId(customer.getId());
        return applications.stream()
                .map(application -> toDetailsResponse(application, customer))
                .toList();
    }

    /**
     * Applies a card decision event idempotently to an existing CreditApplication.
     * - Exact duplicate events are ignored without mutating the record.
     * - Terminal states (APPROVED, REJECTED, FAILED) reject conflicting replay overwrites.
     * - PROCESSING and DOCUMENTS_REQUIRED may transition to a valid decision status.
     */
    @Transactional
    public void processCardDecision(CardDecisionCompletedEvent event) {
        String normalizedStatus = validateDecisionEvent(event);
        String applicationId = event.getApplicationId().trim();

        CreditApplication application = creditApplicationRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> {
                    log.error("Received card decision event for unknown applicationId={}", applicationId);
                    return new ResourceNotFoundException("Application not found with ID: " + applicationId);
                });

        String normalizedCardType = event.getCardType() != null ? event.getCardType().trim() : null;

        if (isExactDuplicateDecision(application, normalizedStatus, normalizedCardType, event)) {
            log.info(
                    "Ignoring duplicate card decision event for applicationId={} status={}",
                    applicationId,
                    normalizedStatus
            );
            return;
        }

        if (application.getStatus() != null && TERMINAL_STATUSES.contains(application.getStatus())) {
            log.warn(
                    "Ignoring conflicting card decision replay for applicationId={}. Current status={} incoming status={}",
                    applicationId,
                    application.getStatus(),
                    normalizedStatus
            );
            return;
        }

        application.setStatus(normalizedStatus);
        application.setCreditScore(event.getCreditScore());
        application.setCardType(normalizedCardType);
        application.setCreditLimit(event.getCreditLimit());
        application.setUpdatedAt(LocalDateTime.now());

        creditApplicationRepository.save(application);

        log.info(
                "Updated applicationId={} to status={} cardType={} creditScore={}",
                application.getApplicationId(),
                application.getStatus(),
                application.getCardType(),
                application.getCreditScore()
        );
    }

    private String validateDecisionEvent(CardDecisionCompletedEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("CardDecisionCompletedEvent must not be null");
        }
        if (event.getApplicationId() == null || event.getApplicationId().isBlank()) {
            throw new IllegalArgumentException("CardDecisionCompletedEvent applicationId must not be blank");
        }
        if (event.getStatus() == null || event.getStatus().isBlank()) {
            throw new IllegalArgumentException("CardDecisionCompletedEvent status must not be blank");
        }

        String normalizedStatus = event.getStatus().trim().toUpperCase(Locale.ROOT);
        if (!VALID_DECISION_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Unsupported card decision status: " + event.getStatus());
        }
        if (event.getCreditScore() != null && event.getCreditScore() < 0) {
            throw new IllegalArgumentException("Credit score must not be negative");
        }
        if (event.getCreditLimit() != null && event.getCreditLimit().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Credit limit must not be negative");
        }
        return normalizedStatus;
    }

    private boolean isExactDuplicateDecision(
            CreditApplication application,
            String incomingStatus,
            String incomingCardType,
            CardDecisionCompletedEvent event
    ) {
        boolean sameStatus = Objects.equals(application.getStatus(), incomingStatus);
        boolean sameScore = Objects.equals(application.getCreditScore(), event.getCreditScore());
        boolean sameCardType = Objects.equals(application.getCardType(), incomingCardType);
        boolean sameLimit = compareBigDecimals(application.getCreditLimit(), event.getCreditLimit());
        return sameStatus && sameScore && sameCardType && sameLimit;
    }

    private boolean compareBigDecimals(BigDecimal left, BigDecimal right) {
        if (left == null && right == null) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        return left.compareTo(right) == 0;
    }

    private ApplicationDetailsResponse toDetailsResponse(CreditApplication application, Customer customer) {
        return ApplicationDetailsResponse.builder()
                .applicationId(application.getApplicationId())
                .customerId(customer.getId())
                .customerName(customer.getFirstName() + " " + customer.getLastName())
                .email(customer.getEmail())
                .status(application.getStatus())
                .creditScore(application.getCreditScore())
                .cardType(application.getCardType())
                .creditLimit(application.getCreditLimit())
                .createdAt(application.getCreatedAt())
                .updatedAt(application.getUpdatedAt())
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
