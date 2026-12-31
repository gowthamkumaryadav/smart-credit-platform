package com.smartcredit.creditrating.config;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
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
    void kafkaErrorHandler_RoutesNonRetryableIllegalArgumentToDlt() {
        KafkaTemplate<Object, Object> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        KafkaConfig config = new KafkaConfig();
        ReflectionTestUtils.setField(config, "applicationSubmittedDltTopic", "application-submitted-dlt");

        CommonErrorHandler handler = config.kafkaErrorHandler(kafkaTemplate);
        assertThat(handler).isInstanceOf(DefaultErrorHandler.class);

        ConsumerRecord<Object, Object> record = new ConsumerRecord<>(
                "application-submitted", 0, 1L, "APP-BAD", "{\"annualSalary\":-1}"
        );
        Consumer<?, ?> consumer = mock(Consumer.class);
        MessageListenerContainer container = mock(MessageListenerContainer.class);

        boolean handled = ((DefaultErrorHandler) handler).handleOne(
                new IllegalArgumentException("annualSalary must be greater than zero"),
                record,
                consumer,
                container
        );

        assertThat(handled).isTrue();
        verify(kafkaTemplate).send(any(ProducerRecord.class));
    }
}
