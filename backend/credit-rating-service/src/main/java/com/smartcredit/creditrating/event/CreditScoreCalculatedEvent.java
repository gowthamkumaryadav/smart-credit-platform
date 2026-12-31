package com.smartcredit.creditrating.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditScoreCalculatedEvent {

    private String applicationId;
    private Long customerId;
    private Integer creditScore;
}
