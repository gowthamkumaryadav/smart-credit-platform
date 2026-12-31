package com.smartcredit.card.event;

/**
 * Inbound Kafka event consumed from the credit-score-calculated topic.
 * Plain JSON contract (no Spring __TypeId__ header required).
 */
public class CreditScoreCalculatedEvent {

    private String applicationId;
    private String customerId;
    private Integer creditScore;
    private String eventType;

    public CreditScoreCalculatedEvent() {
    }

    public CreditScoreCalculatedEvent(String applicationId, String customerId, Integer creditScore, String eventType) {
        this.applicationId = applicationId;
        this.customerId = customerId;
        this.creditScore = creditScore;
        this.eventType = eventType;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Integer creditScore) {
        this.creditScore = creditScore;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    @Override
    public String toString() {
        return "CreditScoreCalculatedEvent{" +
                "applicationId='" + applicationId + '\'' +
                ", customerId='" + customerId + '\'' +
                ", creditScore=" + creditScore +
                ", eventType='" + eventType + '\'' +
                '}';
    }
}
