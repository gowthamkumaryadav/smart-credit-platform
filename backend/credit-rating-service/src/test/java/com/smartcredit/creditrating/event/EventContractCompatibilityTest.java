package com.smartcredit.creditrating.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EventContractCompatibilityTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void applicationSubmittedEvent_DeserializesPlainJsonFromApplicationService() throws Exception {
        String plainJson = """
                {
                  "applicationId": "APP-1001ABCD",
                  "customerId": 101,
                  "annualSalary": 250000,
                  "existingCardCount": 0,
                  "eventType": "APPLICATION_SUBMITTED"
                }
                """;

        ApplicationSubmittedEvent event = objectMapper.readValue(plainJson, ApplicationSubmittedEvent.class);

        assertThat(event.getApplicationId()).isEqualTo("APP-1001ABCD");
        assertThat(event.getCustomerId()).isEqualTo(101L);
        assertThat(event.getAnnualSalary()).isEqualByComparingTo("250000");
        assertThat(event.getExistingCardCount()).isZero();
        assertThat(event.getEventType()).isEqualTo("APPLICATION_SUBMITTED");
    }

    @Test
    void creditScoreCalculatedEvent_SerializesExpectedPlainJsonFields() throws Exception {
        CreditScoreCalculatedEvent event = CreditScoreCalculatedEvent.builder()
                .applicationId("APP-1001ABCD")
                .customerId(101L)
                .creditScore(500)
                .build();

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(event));

        assertThat(json.get("applicationId").asText()).isEqualTo("APP-1001ABCD");
        assertThat(json.get("customerId").asLong()).isEqualTo(101L);
        assertThat(json.get("creditScore").asInt()).isEqualTo(500);
        assertThat(json.has("__TypeId__")).isFalse();
    }
}
