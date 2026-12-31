package com.smartcredit.creditrating.kafka;

import com.smartcredit.creditrating.event.CreditScoreCalculatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes {@link CreditScoreCalculatedEvent} messages asynchronously as plain JSON
 * (no Spring __TypeId__ header) keyed by applicationId.
 *
 * <p>Note: Database persistence and Kafka publishing are NOT atomic without a
 * Transactional Outbox; failures are logged as errors and exposed via the future.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CreditScoreEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.credit-score-calculated:credit-score-calculated}")
    private String creditScoreCalculatedTopic;

    public CompletableFuture<SendResult<String, Object>> publishCreditScoreCalculated(
            CreditScoreCalculatedEvent event
    ) {
        if (event == null || event.getApplicationId() == null || event.getApplicationId().isBlank()) {
            throw new IllegalArgumentException("CreditScoreCalculatedEvent and applicationId must not be blank");
        }

        try {
            CompletableFuture<SendResult<String, Object>> future =
                    kafkaTemplate.send(creditScoreCalculatedTopic, event.getApplicationId(), event);

            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error(
                            "Failed to publish credit score event for applicationId={} customerId={} to topic={}. Reason={}",
                            event.getApplicationId(),
                            event.getCustomerId(),
                            creditScoreCalculatedTopic,
                            ex.getMessage(),
                            ex
                    );
                } else {
                    log.info(
                            "Published credit score event for applicationId={} customerId={} score={} to topic={} partition={} offset={}",
                            event.getApplicationId(),
                            event.getCustomerId(),
                            event.getCreditScore(),
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                }
            });

            return future;
        } catch (RuntimeException ex) {
            log.error(
                    "Synchronous error while attempting to send credit score event for applicationId={} to topic={}. Reason={}",
                    event.getApplicationId(),
                    creditScoreCalculatedTopic,
                    ex.getMessage(),
                    ex
            );
            return CompletableFuture.failedFuture(ex);
        }
    }
}
