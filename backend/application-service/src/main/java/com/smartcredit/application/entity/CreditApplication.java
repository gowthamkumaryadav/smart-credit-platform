package com.smartcredit.application.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a credit card application and its decision details in application_db.
 * Allowed status values: PROCESSING, APPROVED, DOCUMENTS_REQUIRED, REJECTED, FAILED.
 * Linked to {@link Customer} via a lazy many-to-one foreign key on customer_id,
 * with a read-only customerId column mapping for direct ID access without duplicating writes.
 */
@Entity
@Table(
        name = "credit_applications",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_credit_applications_application_id", columnNames = "application_id")
        },
        indexes = {
                @Index(name = "idx_credit_applications_application_id", columnList = "application_id", unique = true),
                @Index(name = "idx_credit_applications_customer_id", columnList = "customer_id"),
                @Index(name = "idx_credit_applications_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, unique = true, length = 32)
    private String applicationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "customer_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_credit_applications_customer")
    )
    private Customer customer;

    @Column(name = "customer_id", insertable = false, updatable = false)
    private Long customerId;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "credit_score")
    private Integer creditScore;

    @Column(name = "card_type", length = 50)
    private String cardType;

    @Column(name = "credit_limit", precision = 15, scale = 2)
    private BigDecimal creditLimit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getCustomerId() {
        if (this.customerId != null) {
            return this.customerId;
        }
        return this.customer != null ? this.customer.getId() : null;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.status == null || this.status.isBlank()) {
            this.status = "PROCESSING";
        }
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
