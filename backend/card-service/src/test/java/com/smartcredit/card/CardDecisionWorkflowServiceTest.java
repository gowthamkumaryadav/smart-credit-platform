package com.smartcredit.card;

import com.smartcredit.card.client.ApplicationServiceClient;
import com.smartcredit.card.dto.ApplicationCustomerDetails;
import com.smartcredit.card.dto.GenerateVirtualCardRequest;
import com.smartcredit.card.dto.VirtualCardResponse;
import com.smartcredit.card.event.CardDecisionCompletedEvent;
import com.smartcredit.card.event.CreditScoreCalculatedEvent;
import com.smartcredit.card.kafka.CardDecisionEventProducer;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.service.CardDecisionWorkflowService;
import com.smartcredit.card.service.VirtualCardGenerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardDecisionWorkflowServiceTest {

    @Mock
    private ApplicationServiceClient applicationServiceClient;

    @Mock
    private VirtualCardGenerationService virtualCardGenerationService;

    @Mock
    private CardDecisionEventProducer cardDecisionEventProducer;

    private CardDecisionWorkflowService workflowService;

    @BeforeEach
    void setUp() {
        workflowService = new CardDecisionWorkflowService(
                applicationServiceClient,
                virtualCardGenerationService,
                cardDecisionEventProducer
        );
    }

    @Test
    void score500_approvesPlatinumWith40000LimitAndGeneratesCard() {
        assertApprovedFlow("APP-5001", 500, "PLATINUM", new BigDecimal("40000.00"));
    }

    @Test
    void score300_approvesGoldWith20000LimitAndGeneratesCard() {
        assertApprovedFlow("APP-3001", 300, "GOLD", new BigDecimal("20000.00"));
    }

    @Test
    void score150_approvesVisaWith10000LimitAndGeneratesCard() {
        assertApprovedFlow("APP-1501", 150, "VISA", new BigDecimal("10000.00"));
    }

    @Test
    void score50_requiresDocumentsWithoutGeneratingCard() {
        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-0050", "101", 50, "CREDIT_SCORE_CALCULATED"
        );

        CardDecisionCompletedEvent result = workflowService.processCreditScoreCalculated(event);

        assertEquals("APP-0050", result.getApplicationId());
        assertEquals("DOCUMENTS_REQUIRED", result.getStatus());
        assertEquals(50, result.getCreditScore());
        assertNull(result.getCardType());
        assertNull(result.getCreditLimit());

        verifyNoInteractions(applicationServiceClient, virtualCardGenerationService);
        verify(cardDecisionEventProducer).publish(result);
    }

    @Test
    void duplicateApprovedEvent_doesNotGenerateDuplicateCardOrRefetchCustomer() {
        VirtualCardResponse existing = new VirtualCardResponse();
        existing.setId(UUID.randomUUID());
        existing.setApplicationId("APP-DUP1");
        existing.setCustomerId("101");
        existing.setCreditLimit(new BigDecimal("40000.00"));
        existing.setCardStatus(CardStatus.INACTIVE);

        when(virtualCardGenerationService.getByApplicationId("APP-DUP1")).thenReturn(Optional.of(existing));

        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-DUP1", "101", 500, "CREDIT_SCORE_CALCULATED"
        );

        CardDecisionCompletedEvent result = workflowService.processCreditScoreCalculated(event);

        assertEquals("APP-DUP1", result.getApplicationId());
        assertEquals("APPROVED", result.getStatus());
        assertEquals("PLATINUM", result.getCardType());
        assertEquals(new BigDecimal("40000.00"), result.getCreditLimit());

        verify(virtualCardGenerationService, never()).generateVirtualCard(any());
        verifyNoInteractions(applicationServiceClient);
        verify(cardDecisionEventProducer).publish(result);
    }

    @Test
    void concurrentDuplicateCreation_recoversExistingCardAndPublishesDecision() {
        ApplicationCustomerDetails details = new ApplicationCustomerDetails(
                "APP-RACE", 101L, "Asha Rao", "asha@example.com", "PENDING_APPROVAL"
        );
        VirtualCardResponse existingAfterRace = new VirtualCardResponse();
        existingAfterRace.setId(UUID.randomUUID());
        existingAfterRace.setApplicationId("APP-RACE");
        existingAfterRace.setCustomerId("101");
        existingAfterRace.setCreditLimit(new BigDecimal("20000.00"));

        when(virtualCardGenerationService.getByApplicationId("APP-RACE"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existingAfterRace));
        when(applicationServiceClient.getApplicationDetails("APP-RACE")).thenReturn(details);
        when(virtualCardGenerationService.generateVirtualCard(any(GenerateVirtualCardRequest.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint"));

        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-RACE", "101", 300, "CREDIT_SCORE_CALCULATED"
        );

        CardDecisionCompletedEvent result = workflowService.processCreditScoreCalculated(event);

        assertEquals("APPROVED", result.getStatus());
        assertEquals("GOLD", result.getCardType());
        assertEquals(new BigDecimal("20000.00"), result.getCreditLimit());
        verify(cardDecisionEventProducer).publish(result);
    }

    @Test
    void unsupportedScore_throwsIllegalArgumentWithoutSideEffects() {
        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-BAD1", "101", 250, "CREDIT_SCORE_CALCULATED"
        );

        assertThrows(IllegalArgumentException.class, () -> workflowService.processCreditScoreCalculated(event));
        verifyNoInteractions(applicationServiceClient, virtualCardGenerationService, cardDecisionEventProducer);
    }

    @Test
    void invalidPayload_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> workflowService.processCreditScoreCalculated(null));
        assertThrows(IllegalArgumentException.class, () ->
                workflowService.processCreditScoreCalculated(new CreditScoreCalculatedEvent(" ", "101", 500, null)));
        assertThrows(IllegalArgumentException.class, () ->
                workflowService.processCreditScoreCalculated(new CreditScoreCalculatedEvent("APP-1", "101", null, null)));
        verifyNoInteractions(applicationServiceClient, virtualCardGenerationService, cardDecisionEventProducer);
    }

    @Test
    void customerIdMismatch_throwsIllegalArgumentWithoutIssuingCard() {
        ApplicationCustomerDetails details = new ApplicationCustomerDetails(
                "APP-MISMATCH", 202L, "Ravi Kumar", "ravi@example.com", "PENDING_APPROVAL"
        );
        when(virtualCardGenerationService.getByApplicationId("APP-MISMATCH")).thenReturn(Optional.empty());
        when(applicationServiceClient.getApplicationDetails("APP-MISMATCH")).thenReturn(details);

        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-MISMATCH", "101", 500, "CREDIT_SCORE_CALCULATED"
        );

        assertThrows(IllegalArgumentException.class, () -> workflowService.processCreditScoreCalculated(event));
        verify(virtualCardGenerationService, never()).generateVirtualCard(any());
        verifyNoInteractions(cardDecisionEventProducer);
    }

    @Test
    void applicationServiceFailure_propagatesWithoutIssuingCardOrPublishing() {
        when(virtualCardGenerationService.getByApplicationId("APP-HTTP")).thenReturn(Optional.empty());
        when(applicationServiceClient.getApplicationDetails("APP-HTTP"))
                .thenThrow(new RestClientException("Application Service unavailable"));

        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-HTTP", "101", 500, "CREDIT_SCORE_CALCULATED"
        );

        assertThrows(RestClientException.class, () -> workflowService.processCreditScoreCalculated(event));
        verify(virtualCardGenerationService, never()).generateVirtualCard(any());
        verifyNoInteractions(cardDecisionEventProducer);
    }

    @Test
    void kafkaPublishFailure_propagatesExceptionForRetry() {
        ApplicationCustomerDetails details = new ApplicationCustomerDetails(
                "APP-PUBFAIL", 101L, "Priya Sharma", "priya@example.com", "PENDING_APPROVAL"
        );
        VirtualCardResponse issued = new VirtualCardResponse();
        issued.setId(UUID.randomUUID());
        issued.setApplicationId("APP-PUBFAIL");
        issued.setCustomerId("101");
        issued.setCreditLimit(new BigDecimal("10000.00"));

        when(virtualCardGenerationService.getByApplicationId("APP-PUBFAIL")).thenReturn(Optional.empty());
        when(applicationServiceClient.getApplicationDetails("APP-PUBFAIL")).thenReturn(details);
        when(virtualCardGenerationService.generateVirtualCard(any(GenerateVirtualCardRequest.class)))
                .thenReturn(issued);
        doThrow(new IllegalStateException("Kafka broker down"))
                .when(cardDecisionEventProducer).publish(any(CardDecisionCompletedEvent.class));

        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-PUBFAIL", "101", 150, "CREDIT_SCORE_CALCULATED"
        );

        assertThrows(IllegalStateException.class, () -> workflowService.processCreditScoreCalculated(event));
    }

    private void assertApprovedFlow(String applicationId, int score, String expectedType, BigDecimal expectedLimit) {
        ApplicationCustomerDetails details = new ApplicationCustomerDetails(
                applicationId, 101L, "Priya Sharma", "priya@example.com", "PENDING_APPROVAL"
        );
        VirtualCardResponse generated = new VirtualCardResponse();
        generated.setId(UUID.randomUUID());
        generated.setApplicationId(applicationId);
        generated.setCustomerId("101");
        generated.setCardHolderName("PRIYA SHARMA");
        generated.setCreditLimit(expectedLimit);
        generated.setCardStatus(CardStatus.INACTIVE);

        when(virtualCardGenerationService.getByApplicationId(applicationId)).thenReturn(Optional.empty());
        when(applicationServiceClient.getApplicationDetails(applicationId)).thenReturn(details);
        when(virtualCardGenerationService.generateVirtualCard(any(GenerateVirtualCardRequest.class)))
                .thenReturn(generated);

        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                applicationId, "101", score, "CREDIT_SCORE_CALCULATED"
        );

        CardDecisionCompletedEvent result = workflowService.processCreditScoreCalculated(event);

        ArgumentCaptor<GenerateVirtualCardRequest> reqCaptor = ArgumentCaptor.forClass(GenerateVirtualCardRequest.class);
        verify(virtualCardGenerationService).generateVirtualCard(reqCaptor.capture());
        GenerateVirtualCardRequest sentReq = reqCaptor.getValue();
        assertEquals(applicationId, sentReq.getApplicationId());
        assertEquals("101", sentReq.getCustomerId());
        assertEquals("Priya Sharma", sentReq.getCardHolderName());
        assertEquals(expectedLimit, sentReq.getCreditLimit());

        assertEquals(applicationId, result.getApplicationId());
        assertEquals("APPROVED", result.getStatus());
        assertEquals(score, result.getCreditScore());
        assertEquals(expectedType, result.getCardType());
        assertEquals(expectedLimit, result.getCreditLimit());

        verify(cardDecisionEventProducer).publish(result);
    }
}
