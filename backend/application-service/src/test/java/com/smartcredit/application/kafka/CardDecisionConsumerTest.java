package com.smartcredit.application.kafka;

import com.smartcredit.application.event.CardDecisionCompletedEvent;
import com.smartcredit.application.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CardDecisionConsumerTest {

    @Mock
    private ApplicationService applicationService;

    @InjectMocks
    private CardDecisionConsumer consumer;

    @Test
    void consumeCardDecision_DelegatesToApplicationService() {
        CardDecisionCompletedEvent event = CardDecisionCompletedEvent.builder()
                .applicationId("APP-1001ABCD")
                .status("APPROVED")
                .creditScore(500)
                .cardType("PLATINUM")
                .creditLimit(new BigDecimal("40000"))
                .build();

        consumer.consumeCardDecision(event, "card-decision-completed", 0, 5L);

        verify(applicationService).processCardDecision(event);
    }

    @Test
    void consumeCardDecision_ProcessingFailure_PropagatesExceptionForErrorHandler() {
        CardDecisionCompletedEvent event = CardDecisionCompletedEvent.builder()
                .applicationId("APP-1001ABCD")
                .status("APPROVED")
                .build();
        doThrow(new RuntimeException("Database unavailable"))
                .when(applicationService).processCardDecision(event);

        assertThatThrownBy(() -> consumer.consumeCardDecision(event, "card-decision-completed", 0, 6L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Database unavailable");
    }
}
