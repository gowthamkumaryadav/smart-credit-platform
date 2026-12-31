package com.smartcredit.creditrating.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Mirrors ApplicationSubmittedEvent produced by application-service as plain JSON.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplicationSubmittedEvent {

    public static final String EXPECTED_EVENT_TYPE = "APPLICATION_SUBMITTED";

    private String applicationId;
    private Long customerId;
    private BigDecimal annualSalary;
    private Integer existingCardCount;
    private String eventType;
}
