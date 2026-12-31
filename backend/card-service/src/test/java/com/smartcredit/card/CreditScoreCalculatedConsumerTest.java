package com.smartcredit.card;

import com.smartcredit.card.event.CreditScoreCalculatedEvent;
import com.smartcredit.card.kafka.CreditScoreCalculatedConsumer;
import com.smartcredit.card.service.CardDecisionWorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditScoreCalculatedConsumerTest {

    @Mock
    private CardDecisionWorkflowService workflowService;

    private CreditScoreCalculatedConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new CreditScoreCalculatedConsumer(workflowService);
    }

    @Test
    void consumeCreditScoreCalculated_delegatesToWorkflowService() {
        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-2001", "101", 500, "CREDIT_SCORE_CALCULATED"
        );

        consumer.consumeCreditScoreCalculated(event, "credit-score-calculated", 0, 12L);

        verify(workflowService).processCreditScoreCalculated(event);
    }

    @Test
    void consumeCreditScoreCalculated_propagatesExceptionsForRetryAndDlt() {
        CreditScoreCalculatedEvent event = new CreditScoreCalculatedEvent(
                "APP-2002", "101", 999, "CREDIT_SCORE_CALCULATED"
        );
        when(workflowService.processCreditScoreCalculated(event))
                .thenThrow(new IllegalArgumentException("Unsupported credit score: 999"));

        assertThrows(IllegalArgumentException.class, () ->
                consumer.consumeCreditScoreCalculated(event, "credit-score-calculated", 0, 13L));
    }
}
