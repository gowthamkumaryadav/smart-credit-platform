package com.smartcredit.card.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable security audit trail for sensitive card credential operations.
 * Intentionally never stores plaintext PINs, hashes, full card numbers, or identity documents.
 */
@Entity
@Table(
        name = "card_security_audit",
        indexes = {
                @Index(name = "idx_card_security_audit_application_id", columnList = "application_id"),
                @Index(name = "idx_card_security_audit_card_id", columnList = "card_id")
        }
)
public class CardSecurityAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "card_id", nullable = false, updatable = false)
    private UUID cardId;

    @Column(name = "application_id", nullable = false, updatable = false, length = 64)
    private String applicationId;

    @Column(name = "customer_id", nullable = false, updatable = false, length = 64)
    private String customerId;

    @Column(name = "action", nullable = false, updatable = false, length = 50)
    private String action;

    @Column(name = "masked_card_number", nullable = false, updatable = false, length = 19)
    private String maskedCardNumber;

    @Column(name = "details", nullable = false, updatable = false, length = 250)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public CardSecurityAudit() {
    }

    public CardSecurityAudit(
            UUID cardId,
            String applicationId,
            String customerId,
            String action,
            String maskedCardNumber,
            String details,
            Instant createdAt) {
        this.cardId = cardId;
        this.applicationId = applicationId;
        this.customerId = customerId;
        this.action = action;
        this.maskedCardNumber = maskedCardNumber;
        this.details = details;
        this.createdAt = createdAt;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getCardId() {
        return cardId;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getAction() {
        return action;
    }

    public String getMaskedCardNumber() {
        return maskedCardNumber;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
