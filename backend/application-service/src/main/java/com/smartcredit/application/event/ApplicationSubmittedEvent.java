package com.smartcredit.application.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplicationSubmittedEvent {

    public static final String EVENT_TYPE = "APPLICATION_SUBMITTED";

    private String applicationId;
    private Long customerId;
    private BigDecimal annualSalary;
    private Integer existingCardCount;
    private String eventType;
}

