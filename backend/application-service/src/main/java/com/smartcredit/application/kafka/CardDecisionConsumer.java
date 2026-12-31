package com.smartcredit.application.kafka;

import com.smartcredit.application.event.CardDecisionCompletedEvent;
import com.smartcredit.application.service.ApplicationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumes plain-JSON card decision events from the card-decision-completed topic
 * and delegates idempotent persistence to {@link ApplicationService}.
 * Exceptions intentionally propagate so Spring Kafka's error handler retries
 * or routes failed records to the DLT instead of acknowledging them as successful.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CardDecisionConsumer {

    private final ApplicationService applicationService;

    @KafkaListener(
            topics = "${app.kafka.topics.card-decision-completed:card-decision-completed}",
            groupId = "${spring.kafka.consumer.group-id:application-service-group}"
    )
    public void consumeCardDecision(
            @Payload CardDecisionCompletedEvent event,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.RECEIVED_PARTITION, required = false) Integer partition,
            @Header(value = KafkaHeaders.OFFSET, required = false) Long offset
    ) {
        log.info(
                "Received card decision event topic={} partition={} offset={} applicationId={} status={}",
                topic,
                partition,
                offset,
                event != null ? event.getApplicationId() : null,
                event != null ? event.getStatus() : null
        );
        applicationService.processCardDecision(event);
    }
}
