package com.smartcredit.creditrating.kafka;

import com.smartcredit.creditrating.event.CreditScoreCalculatedEvent;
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

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditScoreEventProducerTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private CreditScoreEventProducer producer;

    @BeforeEach
    void setUp() {
        producer = new CreditScoreEventProducer(kafkaTemplate);
        ReflectionTestUtils.setField(producer, "creditScoreCalculatedTopic", "credit-score-calculated");
    }

    @Test
    void publishCreditScoreCalculated_Success_SendsKeyedByApplicationId() {
        CreditScoreCalculatedEvent event = sampleEvent();
        RecordMetadata metadata = new RecordMetadata(
                new TopicPartition("credit-score-calculated", 0), 0L, 0, 0L, 0, 0
        );
        @SuppressWarnings("unchecked")
        SendResult<String, Object> sendResult = mock(SendResult.class);
        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        when(kafkaTemplate.send(eq("credit-score-calculated"), eq("APP-1001ABCD"), eq(event)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

        CompletableFuture<SendResult<String, Object>> result = producer.publishCreditScoreCalculated(event);

        assertThat(result).isCompletedWithValue(sendResult);
        verify(kafkaTemplate).send("credit-score-calculated", "APP-1001ABCD", event);
    }

    @Test
    void publishCreditScoreCalculated_AsyncFailure_ReturnsFailedFuture() {
        CreditScoreCalculatedEvent event = sampleEvent();
        CompletableFuture<SendResult<String, Object>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("Broker down"));
        when(kafkaTemplate.send(eq("credit-score-calculated"), eq("APP-1001ABCD"), eq(event)))
                .thenReturn(failed);

        CompletableFuture<SendResult<String, Object>> result = producer.publishCreditScoreCalculated(event);

        assertThat(result).isCompletedExceptionally();
        assertThatThrownBy(result::join).hasCauseInstanceOf(RuntimeException.class)
                .hasMessageContaining("Broker down");
    }

    @Test
    void publishCreditScoreCalculated_SynchronousError_ReturnsFailedFuture() {
        CreditScoreCalculatedEvent event = sampleEvent();
        when(kafkaTemplate.send(eq("credit-score-calculated"), eq("APP-1001ABCD"), eq(event)))
                .thenThrow(new IllegalStateException("Producer closed"));

        CompletableFuture<SendResult<String, Object>> result = producer.publishCreditScoreCalculated(event);

        assertThat(result).isCompletedExceptionally();
        assertThatThrownBy(result::join).hasCauseInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Producer closed");
    }

    @Test
    void publishCreditScoreCalculated_InvalidEvent_ThrowsIllegalArgumentException() {
        assertThatThrownBy(() -> producer.publishCreditScoreCalculated(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private CreditScoreCalculatedEvent sampleEvent() {
        return CreditScoreCalculatedEvent.builder()
                .applicationId("APP-1001ABCD")
                .customerId(101L)
                .creditScore(500)
                .build();
    }
}
