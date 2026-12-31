package com.smartcredit.card.event;

import java.math.BigDecimal;

/**
 * Outbound Kafka event published to the card-decision-completed topic.
 * Matches application-service's CardDecisionCompletedEvent schema (plain JSON).
 */
public class CardDecisionCompletedEvent {

    private String applicationId;
    private String status;
    private Integer creditScore;
    private String cardType;
    private BigDecimal creditLimit;

    public CardDecisionCompletedEvent() {
    }

    public CardDecisionCompletedEvent(
            String applicationId,
            String status,
            Integer creditScore,
            String cardType,
            BigDecimal creditLimit) {
        this.applicationId = applicationId;
        this.status = status;
        this.creditScore = creditScore;
        this.cardType = cardType;
        this.creditLimit = creditLimit;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Integer creditScore) {
        this.creditScore = creditScore;
    }

    public String getCardType() {
        return cardType;
    }

    public void setCardType(String cardType) {
        this.cardType = cardType;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }

    @Override
    public String toString() {
        return "CardDecisionCompletedEvent{" +
                "applicationId='" + applicationId + '\'' +
                ", status='" + status + '\'' +
                ", creditScore=" + creditScore +
                ", cardType='" + cardType + '\'' +
                ", creditLimit=" + creditLimit +
                '}';
    }
}
