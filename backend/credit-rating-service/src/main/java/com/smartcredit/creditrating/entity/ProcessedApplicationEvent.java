package com.smartcredit.creditrating.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Tracks processed application-submitted events by applicationId so duplicate
 * Kafka deliveries are ignored idempotently across service restarts.
 */
@Entity
@Table(
        name = "processed_application_events",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_processed_app_events_application_id", columnNames = "application_id")
        },
        indexes = {
                @Index(name = "idx_processed_app_events_application_id", columnList = "application_id", unique = true)
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcessedApplicationEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, unique = true, length = 64)
    private String applicationId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "credit_score", nullable = false)
    private Integer creditScore;

    @Column(name = "processed_at", nullable = false, updatable = false)
    private LocalDateTime processedAt;

    @PrePersist
    protected void onCreate() {
        if (this.processedAt == null) {
            this.processedAt = LocalDateTime.now();
        }
    }
}
