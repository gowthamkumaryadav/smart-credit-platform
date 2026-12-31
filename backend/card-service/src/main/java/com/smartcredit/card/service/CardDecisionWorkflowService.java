package com.smartcredit.card.service;

import com.smartcredit.card.client.ApplicationServiceClient;
import com.smartcredit.card.dto.ApplicationCustomerDetails;
import com.smartcredit.card.dto.GenerateVirtualCardRequest;
import com.smartcredit.card.dto.VirtualCardResponse;
import com.smartcredit.card.event.CardDecisionCompletedEvent;
import com.smartcredit.card.event.CreditScoreCalculatedEvent;
import com.smartcredit.card.kafka.CardDecisionEventProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Orchestrates the event-driven card approval workflow:
 * evaluates credit score rules, ensures idempotent virtual card issuance via
 * {@link VirtualCardGenerationService}, and publishes card-decision-completed events.
 */
@Service
public class CardDecisionWorkflowService {

    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_DOCUMENTS_REQUIRED = "DOCUMENTS_REQUIRED";

    public static final String CARD_PLATINUM = "PLATINUM";
    public static final String CARD_GOLD = "GOLD";
    public static final String CARD_VISA = "VISA";

    public static final BigDecimal LIMIT_PLATINUM = new BigDecimal("40000.00");
    public static final BigDecimal LIMIT_GOLD = new BigDecimal("20000.00");
    public static final BigDecimal LIMIT_VISA = new BigDecimal("10000.00");

    private static final Logger log = LoggerFactory.getLogger(CardDecisionWorkflowService.class);

    private final ApplicationServiceClient applicationServiceClient;
    private final VirtualCardGenerationService virtualCardGenerationService;
    private final CardDecisionEventProducer cardDecisionEventProducer;

    public CardDecisionWorkflowService(
            ApplicationServiceClient applicationServiceClient,
            VirtualCardGenerationService virtualCardGenerationService,
            CardDecisionEventProducer cardDecisionEventProducer) {
        this.applicationServiceClient = applicationServiceClient;
        this.virtualCardGenerationService = virtualCardGenerationService;
        this.cardDecisionEventProducer = cardDecisionEventProducer;
    }

    public CardDecisionCompletedEvent processCreditScoreCalculated(CreditScoreCalculatedEvent event) {
        validateEvent(event);

        String applicationId = event.getApplicationId().trim();
        int creditScore = event.getCreditScore();
        DecisionRule decision = evaluateDecision(creditScore);

        CardDecisionCompletedEvent completedEvent;
        if (STATUS_APPROVED.equals(decision.status())) {
            VirtualCardResponse issuedCard = ensureVirtualCardIssued(event, applicationId, decision);
            completedEvent = new CardDecisionCompletedEvent(
                    applicationId,
                    STATUS_APPROVED,
                    creditScore,
                    decision.cardType(),
                    issuedCard.getCreditLimit() != null ? issuedCard.getCreditLimit() : decision.creditLimit()
            );
        } else {
            log.info("Application applicationId={} requires documents (creditScore={}); skipping card generation",
                    applicationId, creditScore);
            completedEvent = new CardDecisionCompletedEvent(
                    applicationId,
                    STATUS_DOCUMENTS_REQUIRED,
                    creditScore,
                    null,
                    null
            );
        }

        cardDecisionEventProducer.publish(completedEvent);
        return completedEvent;
    }

    public DecisionRule evaluateDecision(Integer creditScore) {
        if (creditScore == null) {
            throw new IllegalArgumentException("creditScore is required.");
        }
        return switch (creditScore) {
            case 500 -> new DecisionRule(STATUS_APPROVED, CARD_PLATINUM, LIMIT_PLATINUM);
            case 300 -> new DecisionRule(STATUS_APPROVED, CARD_GOLD, LIMIT_GOLD);
            case 150 -> new DecisionRule(STATUS_APPROVED, CARD_VISA, LIMIT_VISA);
            case 50 -> new DecisionRule(STATUS_DOCUMENTS_REQUIRED, null, null);
            default -> throw new IllegalArgumentException("Unsupported credit score: " + creditScore);
        };
    }

    private VirtualCardResponse ensureVirtualCardIssued(
            CreditScoreCalculatedEvent event,
            String applicationId,
            DecisionRule decision) {
        Optional<VirtualCardResponse> existingCard = virtualCardGenerationService.getByApplicationId(applicationId);
        if (existingCard.isPresent()) {
            log.info("Duplicate credit score event for applicationId={}; reusing existing card id={}",
                    applicationId, existingCard.get().getId());
            return existingCard.get();
        }

        ApplicationCustomerDetails customerDetails = applicationServiceClient.getApplicationDetails(applicationId);
        String resolvedCustomerId = String.valueOf(customerDetails.getCustomerId());

        if (event.getCustomerId() != null && !event.getCustomerId().isBlank()
                && !event.getCustomerId().trim().equals(resolvedCustomerId)) {
            throw new IllegalArgumentException(
                    "Customer ID mismatch for applicationId=" + applicationId
            );
        }

        GenerateVirtualCardRequest request = new GenerateVirtualCardRequest();
        request.setApplicationId(applicationId);
        request.setCustomerId(resolvedCustomerId);
        request.setCardHolderName(customerDetails.getCustomerName());
        request.setCreditLimit(decision.creditLimit());

        try {
            return virtualCardGenerationService.generateVirtualCard(request);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Concurrent duplicate card creation detected for applicationId={}; fetching existing card",
                    applicationId);
            return virtualCardGenerationService.getByApplicationId(applicationId)
                    .orElseThrow(() -> ex);
        }
    }

    private void validateEvent(CreditScoreCalculatedEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("CreditScoreCalculatedEvent payload is required.");
        }
        if (event.getApplicationId() == null || event.getApplicationId().isBlank()) {
            throw new IllegalArgumentException("applicationId is required in CreditScoreCalculatedEvent.");
        }
        if (event.getCreditScore() == null) {
            throw new IllegalArgumentException("creditScore is required in CreditScoreCalculatedEvent.");
        }
    }

    public record DecisionRule(String status, String cardType, BigDecimal creditLimit) {
    }
}
