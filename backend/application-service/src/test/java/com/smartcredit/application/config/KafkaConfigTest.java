package com.smartcredit.application.config;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KafkaConfigTest {

    @Test
    @SuppressWarnings("unchecked")
    void kafkaErrorHandler_RoutesNonRetryableIllegalArgumentToDltImmediately() {
        KafkaTemplate<Object, Object> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(org.apache.kafka.clients.producer.ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        KafkaConfig config = new KafkaConfig();
        ReflectionTestUtils.setField(config, "cardDecisionDltTopic", "card-decision-completed-dlt");

        CommonErrorHandler handler = config.kafkaErrorHandler(kafkaTemplate);
        assertThat(handler).isInstanceOf(DefaultErrorHandler.class);

        ConsumerRecord<Object, Object> record = new ConsumerRecord<>(
                "card-decision-completed", 0, 1L, "APP-1001", "{\"status\":\"INVALID\"}"
        );
        Consumer<?, ?> consumer = mock(Consumer.class);
        MessageListenerContainer container = mock(MessageListenerContainer.class);

        boolean handled = ((DefaultErrorHandler) handler).handleOne(
                new IllegalArgumentException("Unsupported card decision status: INVALID"),
                record,
                consumer,
                container
        );

        assertThat(handled).isTrue();
        verify(kafkaTemplate).send(any(org.apache.kafka.clients.producer.ProducerRecord.class));
    }
}
