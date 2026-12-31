package com.smartcredit.creditrating.service;

import com.smartcredit.creditrating.entity.CreditScoreRecord;
import com.smartcredit.creditrating.entity.ProcessedApplicationEvent;
import com.smartcredit.creditrating.event.ApplicationSubmittedEvent;
import com.smartcredit.creditrating.event.CreditScoreCalculatedEvent;
import com.smartcredit.creditrating.kafka.CreditScoreEventProducer;
import com.smartcredit.creditrating.repository.CreditScoreRepository;
import com.smartcredit.creditrating.repository.ProcessedApplicationEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditRatingServiceTest {

    @Mock
    private CreditScoreRepository creditScoreRepository;

    @Mock
    private ProcessedApplicationEventRepository processedApplicationEventRepository;

    @Mock
    private CreditScoreEventProducer creditScoreEventProducer;

    @InjectMocks
    private CreditRatingService creditRatingService;

    @Test
    void calculateCreditScore_AppliesExactHackathonBoundaryRules() {
        // existingCardCount >= 2 takes precedence over salary
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("350000"), 2)).isEqualTo(300);
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("10000"), 3)).isEqualTo(300);

        // salary > 200000
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("200000.01"), 0)).isEqualTo(500);
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("250000"), 1)).isEqualTo(500);

        // 50000 <= salary <= 200000
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("200000"), 0)).isEqualTo(150);
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("50000"), 0)).isEqualTo(150);

        // salary < 50000
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("49999.99"), 0)).isEqualTo(50);
        assertThat(creditRatingService.calculateCreditScore(new BigDecimal("10000"), 1)).isEqualTo(50);
    }

    @Test
    void processApplicationSubmitted_NewCustomer_CalculatesPersistsAndPublishes() {
        ApplicationSubmittedEvent event = sampleEvent("APP-1001ABCD", 101L, "250000", 0);
        when(processedApplicationEventRepository.existsByApplicationId("APP-1001ABCD")).thenReturn(false);
        when(creditScoreRepository.findByCustomerId(101L)).thenReturn(Optional.empty());

        creditRatingService.processApplicationSubmitted(event);

        ArgumentCaptor<CreditScoreRecord> scoreCaptor = ArgumentCaptor.forClass(CreditScoreRecord.class);
        verify(creditScoreRepository).save(scoreCaptor.capture());
        assertThat(scoreCaptor.getValue().getCustomerId()).isEqualTo(101L);
        assertThat(scoreCaptor.getValue().getCreditScore()).isEqualTo(500);

        ArgumentCaptor<ProcessedApplicationEvent> processedCaptor = ArgumentCaptor.forClass(ProcessedApplicationEvent.class);
        verify(processedApplicationEventRepository).save(processedCaptor.capture());
        assertThat(processedCaptor.getValue().getApplicationId()).isEqualTo("APP-1001ABCD");
        assertThat(processedCaptor.getValue().getCreditScore()).isEqualTo(500);

        ArgumentCaptor<CreditScoreCalculatedEvent> eventCaptor = ArgumentCaptor.forClass(CreditScoreCalculatedEvent.class);
        verify(creditScoreEventProducer).publishCreditScoreCalculated(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getApplicationId()).isEqualTo("APP-1001ABCD");
        assertThat(eventCaptor.getValue().getCustomerId()).isEqualTo(101L);
        assertThat(eventCaptor.getValue().getCreditScore()).isEqualTo(500);
    }

    @Test
    void processApplicationSubmitted_ExistingCustomerScore_ReusesWithoutRecalculating() {
        ApplicationSubmittedEvent event = sampleEvent("APP-1002ABCD", 101L, "500000", 0);
        CreditScoreRecord existing = CreditScoreRecord.builder()
                .id(1L)
                .customerId(101L)
                .creditScore(150)
                .build();
        when(processedApplicationEventRepository.existsByApplicationId("APP-1002ABCD")).thenReturn(false);
        when(creditScoreRepository.findByCustomerId(101L)).thenReturn(Optional.of(existing));

        creditRatingService.processApplicationSubmitted(event);

        verify(creditScoreRepository, never()).save(any());

        ArgumentCaptor<ProcessedApplicationEvent> processedCaptor = ArgumentCaptor.forClass(ProcessedApplicationEvent.class);
        verify(processedApplicationEventRepository).save(processedCaptor.capture());
        assertThat(processedCaptor.getValue().getCreditScore()).isEqualTo(150);

        ArgumentCaptor<CreditScoreCalculatedEvent> eventCaptor = ArgumentCaptor.forClass(CreditScoreCalculatedEvent.class);
        verify(creditScoreEventProducer).publishCreditScoreCalculated(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getCreditScore()).isEqualTo(150);
    }

    @Test
    void processApplicationSubmitted_DuplicateApplicationEvent_IsIgnoredIdempotently() {
        ApplicationSubmittedEvent event = sampleEvent("APP-DUP-01", 101L, "250000", 0);
        when(processedApplicationEventRepository.existsByApplicationId("APP-DUP-01")).thenReturn(true);

        creditRatingService.processApplicationSubmitted(event);

        verifyNoInteractions(creditScoreRepository);
        verify(processedApplicationEventRepository, never()).save(any());
        verifyNoInteractions(creditScoreEventProducer);
    }

    @Test
    void processApplicationSubmitted_InvalidEvents_ThrowIllegalArgumentException() {
        assertThatThrownBy(() -> creditRatingService.processApplicationSubmitted(null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> creditRatingService.processApplicationSubmitted(
                sampleEvent("  ", 101L, "250000", 0)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> creditRatingService.processApplicationSubmitted(
                sampleEvent("APP-1", 0L, "250000", 0)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> creditRatingService.processApplicationSubmitted(
                sampleEvent("APP-1", 101L, "0", 0)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> creditRatingService.processApplicationSubmitted(
                sampleEvent("APP-1", 101L, "250000", -1)))
                .isInstanceOf(IllegalArgumentException.class);

        ApplicationSubmittedEvent wrongType = sampleEvent("APP-1", 101L, "250000", 0);
        wrongType.setEventType("OTHER_EVENT");
        assertThatThrownBy(() -> creditRatingService.processApplicationSubmitted(wrongType))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(creditScoreEventProducer);
    }

    @Test
    void processApplicationSubmitted_RepositoryFailure_PropagatesException() {
        ApplicationSubmittedEvent event = sampleEvent("APP-FAIL", 101L, "250000", 0);
        when(processedApplicationEventRepository.existsByApplicationId("APP-FAIL")).thenReturn(false);
        when(creditScoreRepository.findByCustomerId(101L)).thenReturn(Optional.empty());
        when(creditScoreRepository.save(any())).thenThrow(new RuntimeException("DB unavailable"));

        assertThatThrownBy(() -> creditRatingService.processApplicationSubmitted(event))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("DB unavailable");

        verifyNoInteractions(creditScoreEventProducer);
    }

    private ApplicationSubmittedEvent sampleEvent(
            String applicationId,
            Long customerId,
            String annualSalary,
            int existingCardCount
    ) {
        return ApplicationSubmittedEvent.builder()
                .applicationId(applicationId)
                .customerId(customerId)
                .annualSalary(new BigDecimal(annualSalary))
                .existingCardCount(existingCardCount)
                .eventType(ApplicationSubmittedEvent.EXPECTED_EVENT_TYPE)
                .build();
    }
}
