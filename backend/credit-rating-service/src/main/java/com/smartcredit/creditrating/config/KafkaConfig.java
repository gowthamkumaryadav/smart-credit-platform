package com.smartcredit.creditrating.config;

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
 * Configures retry and Dead Letter Topic (DLT) handling for application-submitted consumption.
 * Invalid event payloads fail fast to the DLT; transient errors retry twice with 1s backoff.
 */
@Configuration
@Slf4j
public class KafkaConfig {

    @Value("${app.kafka.topics.application-submitted-dlt:application-submitted-dlt}")
    private String applicationSubmittedDltTopic;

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
                            applicationSubmittedDltTopic,
                            ex.getMessage()
                    );
                    return new TopicPartition(applicationSubmittedDltTopic, record.partition());
                }
        );

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);
        return errorHandler;
    }
}
