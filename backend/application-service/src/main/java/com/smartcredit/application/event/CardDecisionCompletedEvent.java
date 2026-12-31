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
public class CardDecisionCompletedEvent {

    private String applicationId;
    private String status;
    private Integer creditScore;
    private String cardType;
    private BigDecimal creditLimit;
}
