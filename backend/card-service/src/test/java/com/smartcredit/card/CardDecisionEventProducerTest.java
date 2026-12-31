package com.smartcredit.card;

import com.smartcredit.card.event.CardDecisionCompletedEvent;
import com.smartcredit.card.kafka.CardDecisionEventProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardDecisionEventProducerTest {

    @Mock
    private KafkaTemplate<String, CardDecisionCompletedEvent> kafkaTemplate;

    private CardDecisionEventProducer producer;

    @BeforeEach
    void setUp() {
        producer = new CardDecisionEventProducer(kafkaTemplate, "card-decision-completed", 5);
    }

    @Test
    void publish_sendsEventKeyedByApplicationId() {
        CardDecisionCompletedEvent event = new CardDecisionCompletedEvent(
                "APP-1001", "APPROVED", 500, "PLATINUM", new BigDecimal("40000.00")
        );
        RecordMetadata metadata = new RecordMetadata(
                new TopicPartition("card-decision-completed", 0), 0L, 1, 0L, 0, 0
        );
        SendResult<String, CardDecisionCompletedEvent> sendResult = new SendResult<>(
                new ProducerRecord<>("card-decision-completed", "APP-1001", event),
                metadata
        );

        when(kafkaTemplate.send("card-decision-completed", "APP-1001", event))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

        producer.publish(event);

        verify(kafkaTemplate).send(eq("card-decision-completed"), eq("APP-1001"), eq(event));
    }

    @Test
    void publish_whenKafkaSendFails_throwsIllegalStateException() {
        CardDecisionCompletedEvent event = new CardDecisionCompletedEvent(
                "APP-FAIL", "DOCUMENTS_REQUIRED", 50, null, null
        );
        CompletableFuture<SendResult<String, CardDecisionCompletedEvent>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("Broker unavailable"));

        when(kafkaTemplate.send("card-decision-completed", "APP-FAIL", event)).thenReturn(failed);

        assertThrows(IllegalStateException.class, () -> producer.publish(event));
    }

    @Test
    void publish_nullEvent_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> producer.publish(null));
    }
}
