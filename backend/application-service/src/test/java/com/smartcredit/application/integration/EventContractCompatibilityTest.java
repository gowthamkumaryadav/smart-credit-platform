package com.smartcredit.application.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcredit.application.dto.IdentityVerificationResponse;
import com.smartcredit.application.event.ApplicationSubmittedEvent;
import com.smartcredit.application.event.CardDecisionCompletedEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies plain-JSON contract compatibility for cross-service Kafka events
 * and the internal identity verification API used by Student 2's services.
 */
class EventContractCompatibilityTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void applicationSubmittedEvent_SerializesExpectedPlainJsonFields() throws Exception {
        ApplicationSubmittedEvent event = ApplicationSubmittedEvent.builder()
                .applicationId("APP-1001ABCD")
                .customerId(101L)
                .annualSalary(new BigDecimal("250000"))
                .existingCardCount(0)
                .eventType(ApplicationSubmittedEvent.EVENT_TYPE)
                .build();

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(event));

        assertThat(json.get("applicationId").asText()).isEqualTo("APP-1001ABCD");
        assertThat(json.get("customerId").asLong()).isEqualTo(101L);
        assertThat(json.get("annualSalary").decimalValue()).isEqualByComparingTo("250000");
        assertThat(json.get("existingCardCount").asInt()).isZero();
        assertThat(json.get("eventType").asText()).isEqualTo("APPLICATION_SUBMITTED");
        assertThat(json.has("__TypeId__")).isFalse();
    }

    @Test
    void cardDecisionCompletedEvent_DeserializesPlainJsonWithoutTypeHeaders() throws Exception {
        String plainJson = """
                {
                  "applicationId": "APP-1001ABCD",
                  "status": "APPROVED",
                  "creditScore": 500,
                  "cardType": "PLATINUM",
                  "creditLimit": 40000.00
                }
                """;

        CardDecisionCompletedEvent event = objectMapper.readValue(plainJson, CardDecisionCompletedEvent.class);

        assertThat(event.getApplicationId()).isEqualTo("APP-1001ABCD");
        assertThat(event.getStatus()).isEqualTo("APPROVED");
        assertThat(event.getCreditScore()).isEqualTo(500);
        assertThat(event.getCardType()).isEqualTo("PLATINUM");
        assertThat(event.getCreditLimit()).isEqualByComparingTo("40000.00");
    }

    @Test
    void identityVerificationResponse_OmitsCustomerIdWhenUnverified() throws Exception {
        IdentityVerificationResponse unverified = IdentityVerificationResponse.builder()
                .verified(false)
                .message("Customer identity could not be verified")
                .build();

        String json = objectMapper.writeValueAsString(unverified);
        assertThat(json).contains("\"verified\":false");
        assertThat(json).doesNotContain("customerId");
        assertThat(json).doesNotContain("identityDocumentNumber");
    }
}
