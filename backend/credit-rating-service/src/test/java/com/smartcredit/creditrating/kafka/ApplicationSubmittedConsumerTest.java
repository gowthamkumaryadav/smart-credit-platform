package com.smartcredit.creditrating.kafka;

import com.smartcredit.creditrating.event.ApplicationSubmittedEvent;
import com.smartcredit.creditrating.service.CreditRatingService;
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
class ApplicationSubmittedConsumerTest {

    @Mock
    private CreditRatingService creditRatingService;

    @InjectMocks
    private ApplicationSubmittedConsumer consumer;

    @Test
    void consumeApplicationSubmitted_DelegatesToService() {
        ApplicationSubmittedEvent event = ApplicationSubmittedEvent.builder()
                .applicationId("APP-1001ABCD")
                .customerId(101L)
                .annualSalary(new BigDecimal("250000"))
                .existingCardCount(0)
                .eventType(ApplicationSubmittedEvent.EXPECTED_EVENT_TYPE)
                .build();

        consumer.consumeApplicationSubmitted(event, "application-submitted", 0, 1L);

        verify(creditRatingService).processApplicationSubmitted(event);
    }

    @Test
    void consumeApplicationSubmitted_Failure_PropagatesForErrorHandler() {
        ApplicationSubmittedEvent event = ApplicationSubmittedEvent.builder()
                .applicationId("APP-1001ABCD")
                .customerId(101L)
                .build();
        doThrow(new RuntimeException("Processing error"))
                .when(creditRatingService).processApplicationSubmitted(event);

        assertThatThrownBy(() -> consumer.consumeApplicationSubmitted(event, "application-submitted", 0, 2L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Processing error");
    }
}
