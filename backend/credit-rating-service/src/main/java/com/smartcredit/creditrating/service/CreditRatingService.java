package com.smartcredit.creditrating.service;

import com.smartcredit.creditrating.entity.CreditScoreRecord;
import com.smartcredit.creditrating.entity.ProcessedApplicationEvent;
import com.smartcredit.creditrating.event.ApplicationSubmittedEvent;
import com.smartcredit.creditrating.event.CreditScoreCalculatedEvent;
import com.smartcredit.creditrating.kafka.CreditScoreEventProducer;
import com.smartcredit.creditrating.repository.CreditScoreRepository;
import com.smartcredit.creditrating.repository.ProcessedApplicationEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CreditRatingService {

    private static final BigDecimal HIGH_SALARY_THRESHOLD = new BigDecimal("200000");
    private static final BigDecimal MEDIUM_SALARY_THRESHOLD = new BigDecimal("50000");

    private final CreditScoreRepository creditScoreRepository;
    private final ProcessedApplicationEventRepository processedApplicationEventRepository;
    private final CreditScoreEventProducer creditScoreEventProducer;

    /**
     * Validates an application-submitted event, checks duplicate processing idempotently,
     * reuses any existing customer credit score (or calculates & persists a new one per
     * hackathon rules), records the processed applicationId, and publishes
     * credit-score-calculated after transaction commit.
     */
    @Transactional
    public void processApplicationSubmitted(ApplicationSubmittedEvent event) {
        validateEvent(event);

        String applicationId = event.getApplicationId().trim();
        Long customerId = event.getCustomerId();

        if (processedApplicationEventRepository.existsByApplicationId(applicationId)) {
            log.info("Ignoring duplicate application-submitted event for applicationId={}", applicationId);
            return;
        }

        int creditScore = resolveOrCalculateCreditScore(
                customerId,
                event.getAnnualSalary(),
                event.getExistingCardCount()
        );

        ProcessedApplicationEvent processed = ProcessedApplicationEvent.builder()
                .applicationId(applicationId)
                .customerId(customerId)
                .creditScore(creditScore)
                .build();
        processedApplicationEventRepository.save(processed);

        CreditScoreCalculatedEvent outgoing = CreditScoreCalculatedEvent.builder()
                .applicationId(applicationId)
                .customerId(customerId)
                .creditScore(creditScore)
                .build();

        publishAfterCommit(outgoing);
    }

    /**
     * Hackathon credit rating business rules:
     * - existingCardCount >= 2       -> 300
     * - annualSalary > 200,000       -> 500
     * - annualSalary >= 50,000       -> 150
     * - otherwise                    -> 50
     */
    public int calculateCreditScore(BigDecimal annualSalary, int existingCardCount) {
        if (existingCardCount >= 2) {
            return 300;
        } else if (annualSalary.compareTo(HIGH_SALARY_THRESHOLD) > 0) {
            return 500;
        } else if (annualSalary.compareTo(MEDIUM_SALARY_THRESHOLD) >= 0) {
            return 150;
        } else {
            return 50;
        }
    }

    private int resolveOrCalculateCreditScore(Long customerId, BigDecimal annualSalary, int existingCardCount) {
        Optional<CreditScoreRecord> existingOptional = creditScoreRepository.findByCustomerId(customerId);
        if (existingOptional.isPresent()) {
            int existingScore = existingOptional.get().getCreditScore();
            log.info("Reusing existing creditScore={} for customerId={}", existingScore, customerId);
            return existingScore;
        }

        int calculatedScore = calculateCreditScore(annualSalary, existingCardCount);
        CreditScoreRecord record = CreditScoreRecord.builder()
                .customerId(customerId)
                .creditScore(calculatedScore)
                .build();
        creditScoreRepository.save(record);

        log.info("Calculated and persisted creditScore={} for customerId={}", calculatedScore, customerId);
        return calculatedScore;
    }

    private void validateEvent(ApplicationSubmittedEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("ApplicationSubmittedEvent must not be null");
        }
        if (event.getApplicationId() == null || event.getApplicationId().isBlank()) {
            throw new IllegalArgumentException("applicationId must not be blank");
        }
        if (event.getCustomerId() == null || event.getCustomerId() <= 0) {
            throw new IllegalArgumentException("customerId must be a positive number");
        }
        if (event.getAnnualSalary() == null || event.getAnnualSalary().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("annualSalary must be greater than zero");
        }
        if (event.getExistingCardCount() == null || event.getExistingCardCount() < 0) {
            throw new IllegalArgumentException("existingCardCount must be zero or greater");
        }
        if (event.getEventType() != null
                && !event.getEventType().isBlank()
                && !ApplicationSubmittedEvent.EXPECTED_EVENT_TYPE.equals(event.getEventType().trim())) {
            throw new IllegalArgumentException("Unsupported eventType: " + event.getEventType());
        }
    }

    private void publishAfterCommit(CreditScoreCalculatedEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    creditScoreEventProducer.publishCreditScoreCalculated(event);
                }
            });
        } else {
            creditScoreEventProducer.publishCreditScoreCalculated(event);
        }
    }
}
