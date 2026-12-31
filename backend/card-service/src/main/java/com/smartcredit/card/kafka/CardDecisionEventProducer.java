package com.smartcredit.card.kafka;

import com.smartcredit.card.event.CardDecisionCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Publishes card-decision-completed events keyed by applicationId and waits for
 * broker acknowledgement so failed publications propagate to Kafka retry/DLT handling.
 */
@Component
public class CardDecisionEventProducer {

    private static final Logger log = LoggerFactory.getLogger(CardDecisionEventProducer.class);

    private final KafkaTemplate<String, CardDecisionCompletedEvent> kafkaTemplate;
    private final String topic;
    private final long publishTimeoutSeconds;

    public CardDecisionEventProducer(
            KafkaTemplate<String, CardDecisionCompletedEvent> kafkaTemplate,
            @Value("${app.kafka.topics.card-decision-completed:card-decision-completed}") String topic,
            @Value("${app.kafka.publish-timeout-seconds:10}") long publishTimeoutSeconds) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.publishTimeoutSeconds = publishTimeoutSeconds;
    }

    public void publish(CardDecisionCompletedEvent event) {
        if (event == null || event.getApplicationId() == null || event.getApplicationId().isBlank()) {
            throw new IllegalArgumentException("CardDecisionCompletedEvent with applicationId is required.");
        }

        String key = event.getApplicationId().trim();
        try {
            SendResult<String, CardDecisionCompletedEvent> result = kafkaTemplate
                    .send(topic, key, event)
                    .get(publishTimeoutSeconds, TimeUnit.SECONDS);

            if (result != null && result.getRecordMetadata() != null) {
                log.info(
                        "Published card decision event topic={} partition={} offset={} applicationId={} status={} cardType={} creditLimit={}",
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset(),
                        event.getApplicationId(),
                        event.getStatus(),
                        event.getCardType(),
                        event.getCreditLimit()
                );
            } else {
                log.info(
                        "Published card decision event topic={} applicationId={} status={} cardType={} creditLimit={}",
                        topic,
                        event.getApplicationId(),
                        event.getStatus(),
                        event.getCardType(),
                        event.getCreditLimit()
                );
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while publishing card decision event for applicationId={}", key, ex);
            throw new IllegalStateException("Interrupted while publishing card decision event for " + key, ex);
        } catch (Exception ex) {
            log.error("Failed to publish card decision event topic={} applicationId={}: {}",
                    topic, key, ex.getMessage(), ex);
            throw new IllegalStateException("Failed to publish card decision event for " + key, ex);
        }
    }
}
