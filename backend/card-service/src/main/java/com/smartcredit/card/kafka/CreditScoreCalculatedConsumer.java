package com.smartcredit.card.kafka;

import com.smartcredit.card.event.CreditScoreCalculatedEvent;
import com.smartcredit.card.service.CardDecisionWorkflowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumes plain-JSON events from credit-score-calculated and delegates processing
 * to {@link CardDecisionWorkflowService}. Exceptions intentionally propagate so
 * Spring Kafka's error handler retries transient errors and routes poison messages to the DLT.
 */
@Component
public class CreditScoreCalculatedConsumer {

    private static final Logger log = LoggerFactory.getLogger(CreditScoreCalculatedConsumer.class);

    private final CardDecisionWorkflowService workflowService;

    public CreditScoreCalculatedConsumer(CardDecisionWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.credit-score-calculated:credit-score-calculated}",
            groupId = "${spring.kafka.consumer.group-id:card-service-group}"
    )
    public void consumeCreditScoreCalculated(
            @Payload CreditScoreCalculatedEvent event,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.RECEIVED_PARTITION, required = false) Integer partition,
            @Header(value = KafkaHeaders.OFFSET, required = false) Long offset) {
        log.info(
                "Received credit score event topic={} partition={} offset={} applicationId={} creditScore={}",
                topic,
                partition,
                offset,
                event != null ? event.getApplicationId() : null,
                event != null ? event.getCreditScore() : null
        );
        workflowService.processCreditScoreCalculated(event);
    }
}
