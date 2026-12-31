package com.smartcredit.card.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.smartcredit.card.model.CardStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "virtual_cards",
        indexes = {
                @Index(name = "idx_virtual_cards_application_id", columnList = "application_id", unique = true),
                @Index(name = "idx_virtual_cards_customer_id", columnList = "customer_id"),
                @Index(name = "idx_virtual_cards_card_status", columnList = "card_status")
        }
)
public class VirtualCard {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "customer_id", nullable = false, length = 64)
    private String customerId;

    @Column(name = "application_id", nullable = false, unique = true, length = 64)
    private String applicationId;

    /**
     * Securely stored BCrypt hash of the card number. Never persist or expose plaintext values.
     */
    @JsonIgnore
    @Column(name = "card_number_hash", nullable = false, length = 100)
    private String cardNumber;

    @Column(name = "masked_card_number", nullable = false, length = 19)
    private String maskedCardNumber;

    @Column(name = "card_holder_name", nullable = false, length = 150)
    private String cardHolderName;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "credit_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal creditLimit;

    @Enumerated(EnumType.STRING)
    @Column(name = "card_status", nullable = false, length = 20)
    private CardStatus cardStatus = CardStatus.INACTIVE;

    /**
     * Securely stored BCrypt hash of the 4-digit card PIN. Never persist or expose plaintext values.
     */
    @JsonIgnore
    @Column(name = "pin_hash", length = 100)
    private String pinHash;

    /**
     * Securely stored BCrypt hash of the one-time initial PIN. Cleared once first-time PIN change completes.
     */
    @JsonIgnore
    @Column(name = "initial_pin_hash", length = 100)
    private String initialPinHash;

    @Column(name = "credentials_claimed", nullable = false)
    private boolean credentialsClaimed = false;

    @Column(name = "credentials_claimed_at")
    private Instant credentialsClaimedAt;

    @Column(name = "pin_changed", nullable = false)
    private boolean pinChanged = false;

    @Column(name = "pin_changed_at")
    private Instant pinChangedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public VirtualCard() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.cardStatus == null) {
            this.cardStatus = CardStatus.INACTIVE;
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    public String getMaskedCardNumber() {
        return maskedCardNumber;
    }

    public void setMaskedCardNumber(String maskedCardNumber) {
        this.maskedCardNumber = maskedCardNumber;
    }

    public String getCardHolderName() {
        return cardHolderName;
    }

    public void setCardHolderName(String cardHolderName) {
        this.cardHolderName = cardHolderName;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }

    public CardStatus getCardStatus() {
        return cardStatus;
    }

    public void setCardStatus(CardStatus cardStatus) {
        this.cardStatus = cardStatus;
    }

    public String getPinHash() {
        return pinHash;
    }

    public void setPinHash(String pinHash) {
        this.pinHash = pinHash;
    }

    public String getInitialPinHash() {
        return initialPinHash;
    }

    public void setInitialPinHash(String initialPinHash) {
        this.initialPinHash = initialPinHash;
    }

    public boolean isCredentialsClaimed() {
        return credentialsClaimed;
    }

    public void setCredentialsClaimed(boolean credentialsClaimed) {
        this.credentialsClaimed = credentialsClaimed;
    }

    public Instant getCredentialsClaimedAt() {
        return credentialsClaimedAt;
    }

    public void setCredentialsClaimedAt(Instant credentialsClaimedAt) {
        this.credentialsClaimedAt = credentialsClaimedAt;
    }

    public boolean isPinChanged() {
        return pinChanged;
    }

    public void setPinChanged(boolean pinChanged) {
        this.pinChanged = pinChanged;
    }

    public Instant getPinChangedAt() {
        return pinChangedAt;
    }

    public void setPinChangedAt(Instant pinChangedAt) {
        this.pinChangedAt = pinChangedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "VirtualCard{" +
                "id=" + id +
                ", customerId='" + customerId + '\'' +
                ", applicationId='" + applicationId + '\'' +
                ", cardNumber='[PROTECTED]'" +
                ", maskedCardNumber='" + maskedCardNumber + '\'' +
                ", cardHolderName='" + cardHolderName + '\'' +
                ", expiryDate=" + expiryDate +
                ", creditLimit=" + creditLimit +
                ", cardStatus=" + cardStatus +
                ", pinSet=" + (pinHash != null) +
                ", credentialsClaimed=" + credentialsClaimed +
                ", pinChanged=" + pinChanged +
                ", createdAt=" + createdAt +
                '}';
    }
}
