package com.smartcredit.application.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Configures retry and Dead Letter Topic (DLT) handling for Kafka consumers.
 * Invalid event payloads fail fast to the DLT; transient errors retry twice
 * with a 1-second backoff before routing to the DLT.
 */
@Configuration
@Slf4j
public class KafkaConfig {

    @Value("${app.kafka.topics.card-decision-dlt:card-decision-completed-dlt}")
    private String cardDecisionDltTopic;

    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> {
                    log.error(
                            "Routing failed Kafka record topic={} partition={} offset={} to DLT={}. Reason={}",
                            record.topic(),
                            record.partition(),
                            record.offset(),
                            cardDecisionDltTopic,
                            ex.getMessage()
                    );
                    return new TopicPartition(cardDecisionDltTopic, record.partition());
                }
        );

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);
        return errorHandler;
    }
}
