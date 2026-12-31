package com.smartcredit.application.kafka;

import com.smartcredit.application.event.ApplicationSubmittedEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationEventProducerTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private ApplicationEventProducer producer;

    @BeforeEach
    void setUp() {
        producer = new ApplicationEventProducer(kafkaTemplate);
        ReflectionTestUtils.setField(producer, "applicationSubmittedTopic", "application-submitted");
    }

    @Test
    void publishApplicationSubmitted_Success_SendsEventKeyedByApplicationId() {
        ApplicationSubmittedEvent event = sampleEvent();
        RecordMetadata metadata = new RecordMetadata(
                new TopicPartition("application-submitted", 0), 0L, 0, 0L, 0, 0
        );
        @SuppressWarnings("unchecked")
        SendResult<String, Object> sendResult = mock(SendResult.class);
        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        when(kafkaTemplate.send(eq("application-submitted"), eq("APP-1001ABCD"), eq(event)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

        CompletableFuture<SendResult<String, Object>> future = producer.publishApplicationSubmitted(event);

        assertThat(future).isCompletedWithValue(sendResult);
        verify(kafkaTemplate).send("application-submitted", "APP-1001ABCD", event);
    }

    @Test
    void publishApplicationSubmitted_AsyncFailure_ReturnsFailedFuture() {
        ApplicationSubmittedEvent event = sampleEvent();
        CompletableFuture<SendResult<String, Object>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Kafka broker unavailable"));
        when(kafkaTemplate.send(eq("application-submitted"), eq("APP-1001ABCD"), eq(event)))
                .thenReturn(failedFuture);

        CompletableFuture<SendResult<String, Object>> result = producer.publishApplicationSubmitted(event);

        assertThat(result).isCompletedExceptionally();
        assertThatThrownBy(result::join).hasCauseInstanceOf(RuntimeException.class)
                .hasMessageContaining("Kafka broker unavailable");
        verify(kafkaTemplate).send("application-submitted", "APP-1001ABCD", event);
    }

    @Test
    void publishApplicationSubmitted_SynchronousSendError_ReturnsFailedFuture() {
        ApplicationSubmittedEvent event = sampleEvent();
        when(kafkaTemplate.send(eq("application-submitted"), eq("APP-1001ABCD"), eq(event)))
                .thenThrow(new IllegalStateException("Producer closed"));

        CompletableFuture<SendResult<String, Object>> result = producer.publishApplicationSubmitted(event);

        assertThat(result).isCompletedExceptionally();
        assertThatThrownBy(result::join).hasCauseInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Producer closed");
    }

    @Test
    void publishApplicationSubmitted_InvalidEvent_ThrowsIllegalArgumentException() {
        assertThatThrownBy(() -> producer.publishApplicationSubmitted(null))
                .isInstanceOf(IllegalArgumentException.class);

        ApplicationSubmittedEvent blankId = ApplicationSubmittedEvent.builder()
                .applicationId("   ")
                .eventType(ApplicationSubmittedEvent.EVENT_TYPE)
                .build();
        assertThatThrownBy(() -> producer.publishApplicationSubmitted(blankId))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private ApplicationSubmittedEvent sampleEvent() {
        return ApplicationSubmittedEvent.builder()
                .applicationId("APP-1001ABCD")
                .customerId(101L)
                .annualSalary(new BigDecimal("250000"))
                .existingCardCount(0)
                .eventType(ApplicationSubmittedEvent.EVENT_TYPE)
                .build();
    }
}
