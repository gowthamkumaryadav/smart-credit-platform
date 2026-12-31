package com.smartcredit.creditrating.kafka;

import com.smartcredit.creditrating.event.ApplicationSubmittedEvent;
import com.smartcredit.creditrating.service.CreditRatingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumes plain-JSON application-submitted events and delegates idempotent
 * scoring and publishing to {@link CreditRatingService}.
 * Exceptions intentionally propagate so Spring Kafka retries or routes to the DLT.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ApplicationSubmittedConsumer {

    private final CreditRatingService creditRatingService;

    @KafkaListener(
            topics = "${app.kafka.topics.application-submitted:application-submitted}",
            groupId = "${spring.kafka.consumer.group-id:credit-rating-service-group}"
    )
    public void consumeApplicationSubmitted(
            @Payload ApplicationSubmittedEvent event,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.RECEIVED_PARTITION, required = false) Integer partition,
            @Header(value = KafkaHeaders.OFFSET, required = false) Long offset
    ) {
        log.info(
                "Received application-submitted event topic={} partition={} offset={} applicationId={} customerId={}",
                topic,
                partition,
                offset,
                event != null ? event.getApplicationId() : null,
                event != null ? event.getCustomerId() : null
        );
        creditRatingService.processApplicationSubmitted(event);
    }
}
