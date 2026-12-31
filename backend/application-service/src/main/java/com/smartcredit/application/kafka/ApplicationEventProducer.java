package com.smartcredit.application.kafka;

import com.smartcredit.application.event.ApplicationSubmittedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes {@link ApplicationSubmittedEvent} messages asynchronously to Kafka.
 *
 * <p>Note: Database persistence and Kafka publishing are NOT atomic. Broker or
 * serialization failures are logged as errors and exposed via the returned
 * future, rather than falsely reported as published.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.application-submitted:application-submitted}")
    private String applicationSubmittedTopic;

    public CompletableFuture<SendResult<String, Object>> publishApplicationSubmitted(ApplicationSubmittedEvent event) {
        if (event == null || event.getApplicationId() == null || event.getApplicationId().isBlank()) {
            throw new IllegalArgumentException("ApplicationSubmittedEvent and applicationId must not be blank");
        }

        try {
            CompletableFuture<SendResult<String, Object>> future =
                    kafkaTemplate.send(applicationSubmittedTopic, event.getApplicationId(), event);

            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error(
                            "Failed to publish {} event for applicationId={} to topic={}. Event was NOT acknowledged by Kafka. Reason={}",
                            event.getEventType(),
                            event.getApplicationId(),
                            applicationSubmittedTopic,
                            ex.getMessage(),
                            ex
                    );
                } else {
                    log.info(
                            "Published {} event for applicationId={} to topic={} partition={} offset={}",
                            event.getEventType(),
                            event.getApplicationId(),
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                }
            });

            return future;
        } catch (RuntimeException ex) {
            log.error(
                    "Synchronous error while attempting to send {} event for applicationId={} to topic={}. Reason={}",
                    event.getEventType(),
                    event.getApplicationId(),
                    applicationSubmittedTopic,
                    ex.getMessage(),
                    ex
            );
            return CompletableFuture.failedFuture(ex);
        }
    }
}
