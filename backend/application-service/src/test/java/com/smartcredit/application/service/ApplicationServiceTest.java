package com.smartcredit.application.service;

import com.smartcredit.application.dto.ApplicationDetailsResponse;
import com.smartcredit.application.dto.ApplicationRequest;
import com.smartcredit.application.dto.ApplicationResponse;
import com.smartcredit.application.entity.CreditApplication;
import com.smartcredit.application.entity.Customer;
import com.smartcredit.application.event.ApplicationSubmittedEvent;
import com.smartcredit.application.exception.CustomerIdentityConflictException;
import com.smartcredit.application.exception.ResourceNotFoundException;
import com.smartcredit.application.kafka.ApplicationEventProducer;
import com.smartcredit.application.repository.CreditApplicationRepository;
import com.smartcredit.application.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CreditApplicationRepository creditApplicationRepository;

    @Mock
    private ApplicationEventProducer applicationEventProducer;

    @InjectMocks
    private ApplicationService applicationService;

    @Test
    void submitApplication_NewCustomer_SavesCustomerAndApplication() {
        ApplicationRequest request = sampleRequest();

        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com")).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer customer = inv.getArgument(0);
            customer.setId(101L);
            return customer;
        });
        when(creditApplicationRepository.existsByApplicationId(anyString())).thenReturn(false);
        when(creditApplicationRepository.save(any(CreditApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationResponse response = applicationService.submitApplication(request);

        assertThat(response.getApplicationId()).matches("^APP-[A-F0-9]{8}$");
        assertThat(response.getStatus()).isEqualTo("PROCESSING");
        assertThat(response.getMessage()).isEqualTo("Application submitted successfully");

        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(customerCaptor.capture());
        assertThat(customerCaptor.getValue().getEmail()).isEqualTo("gowtham@example.com");
        assertThat(customerCaptor.getValue().getIdentityDocumentType()).isEqualTo("PASSPORT");

        ArgumentCaptor<CreditApplication> appCaptor = ArgumentCaptor.forClass(CreditApplication.class);
        verify(creditApplicationRepository).save(appCaptor.capture());
        assertThat(appCaptor.getValue().getStatus()).isEqualTo("PROCESSING");
        assertThat(appCaptor.getValue().getCustomerId()).isEqualTo(101L);

        ArgumentCaptor<ApplicationSubmittedEvent> eventCaptor = ArgumentCaptor.forClass(ApplicationSubmittedEvent.class);
        verify(applicationEventProducer).publishApplicationSubmitted(eventCaptor.capture());
        ApplicationSubmittedEvent published = eventCaptor.getValue();
        assertThat(published.getApplicationId()).isEqualTo(response.getApplicationId());
        assertThat(published.getCustomerId()).isEqualTo(101L);
        assertThat(published.getAnnualSalary()).isEqualByComparingTo("250000");
        assertThat(published.getExistingCardCount()).isZero();
        assertThat(published.getEventType()).isEqualTo(ApplicationSubmittedEvent.EVENT_TYPE);
    }

    @Test
    void submitApplication_ExistingMatchingCustomer_ReusesWithoutOverwriting() {
        Customer existing = sampleCustomer();
        ApplicationRequest request = sampleRequest();
        request.setFirstName("DifferentName");
        request.setAnnualSalary(new BigDecimal("999999"));

        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com")).thenReturn(Optional.of(existing));
        when(creditApplicationRepository.existsByApplicationId(anyString())).thenReturn(false);
        when(creditApplicationRepository.save(any(CreditApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationResponse response = applicationService.submitApplication(request);

        assertThat(response.getStatus()).isEqualTo("PROCESSING");
        verify(customerRepository, never()).save(any(Customer.class));
        assertThat(existing.getFirstName()).isEqualTo("Gowtham");
        assertThat(existing.getAnnualSalary()).isEqualByComparingTo("250000");

        ArgumentCaptor<CreditApplication> appCaptor = ArgumentCaptor.forClass(CreditApplication.class);
        verify(creditApplicationRepository).save(appCaptor.capture());
        assertThat(appCaptor.getValue().getCustomer()).isSameAs(existing);
        verify(applicationEventProducer).publishApplicationSubmitted(any(ApplicationSubmittedEvent.class));
    }

    @Test
    void submitApplication_MismatchedDocumentNumber_ThrowsConflictWithoutLeakingNumber() {
        Customer existing = sampleCustomer();
        ApplicationRequest request = sampleRequest();
        request.setIdentityDocumentNumber("OTHER99999");

        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> applicationService.submitApplication(request))
                .isInstanceOf(CustomerIdentityConflictException.class)
                .hasMessageNotContaining("DEMO12345")
                .hasMessageNotContaining("OTHER99999");

        verify(customerRepository, never()).save(any(Customer.class));
        verify(creditApplicationRepository, never()).save(any(CreditApplication.class));
        verify(applicationEventProducer, never()).publishApplicationSubmitted(any());
    }

    @Test
    void submitApplication_MismatchedDocumentType_ThrowsConflict() {
        Customer existing = sampleCustomer();
        ApplicationRequest request = sampleRequest();
        request.setIdentityDocumentType("DRIVING_LICENSE");

        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> applicationService.submitApplication(request))
                .isInstanceOf(CustomerIdentityConflictException.class);

        verify(creditApplicationRepository, never()).save(any(CreditApplication.class));
    }

    @Test
    void submitApplication_ApplicationIdCollision_RetriesUntilUnique() {
        Customer existing = sampleCustomer();
        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com")).thenReturn(Optional.of(existing));
        when(creditApplicationRepository.existsByApplicationId(anyString()))
                .thenReturn(true)
                .thenReturn(false);
        when(creditApplicationRepository.save(any(CreditApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationResponse response = applicationService.submitApplication(sampleRequest());

        assertThat(response.getApplicationId()).matches("^APP-[A-F0-9]{8}$");
        verify(creditApplicationRepository).save(any(CreditApplication.class));
    }

    @Test
    void getApplicationById_ExistingApplication_ReturnsDetails() {
        Customer customer = sampleCustomer();
        CreditApplication application = sampleApplication(customer);
        when(creditApplicationRepository.findByApplicationId("APP-1001ABCD"))
                .thenReturn(Optional.of(application));

        ApplicationDetailsResponse response = applicationService.getApplicationById("APP-1001ABCD");

        assertThat(response.getApplicationId()).isEqualTo("APP-1001ABCD");
        assertThat(response.getCustomerId()).isEqualTo(101L);
        assertThat(response.getCustomerName()).isEqualTo("Gowtham Yadav");
        assertThat(response.getEmail()).isEqualTo("gowtham@example.com");
        assertThat(response.getStatus()).isEqualTo("APPROVED");
        assertThat(response.getCreditScore()).isEqualTo(500);
        assertThat(response.getCardType()).isEqualTo("PLATINUM");
        assertThat(response.getCreditLimit()).isEqualByComparingTo("40000.00");
        assertThat(response.getCreatedAt()).isEqualTo(application.getCreatedAt());
        assertThat(response.getUpdatedAt()).isEqualTo(application.getUpdatedAt());
    }

    @Test
    void getApplicationById_MissingApplication_ThrowsNotFound() {
        when(creditApplicationRepository.findByApplicationId("APP-MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.getApplicationById("APP-MISSING"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("APP-MISSING");
    }

    @Test
    void getApplicationsByCustomerEmail_ExistingCustomer_ReturnsApplications() {
        Customer customer = sampleCustomer();
        CreditApplication application = sampleApplication(customer);
        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com"))
                .thenReturn(Optional.of(customer));
        when(creditApplicationRepository.findByCustomerId(101L))
                .thenReturn(List.of(application));

        List<ApplicationDetailsResponse> responses = applicationService
                .getApplicationsByCustomerEmail("  Gowtham@Example.COM ");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getApplicationId()).isEqualTo("APP-1001ABCD");
        assertThat(responses.get(0).getCustomerName()).isEqualTo("Gowtham Yadav");
        assertThat(responses.get(0).getCardType()).isEqualTo("PLATINUM");
    }

    @Test
    void getApplicationsByCustomerEmail_MissingCustomer_ThrowsNotFound() {
        when(customerRepository.findByEmailIgnoreCase("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.getApplicationsByCustomerEmail("unknown@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("unknown@example.com");

        verify(creditApplicationRepository, never()).findByCustomerId(any());
    }

    @Test
    void getApplicationsByCustomerEmail_CustomerWithNoApplications_ReturnsEmptyList() {
        Customer customer = sampleCustomer();
        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com"))
                .thenReturn(Optional.of(customer));
        when(creditApplicationRepository.findByCustomerId(101L))
                .thenReturn(Collections.emptyList());

        List<ApplicationDetailsResponse> responses = applicationService
                .getApplicationsByCustomerEmail("gowtham@example.com");

        assertThat(responses).isEmpty();
    }

    private CreditApplication sampleApplication(Customer customer) {
        LocalDateTime now = LocalDateTime.of(2026, 12, 31, 12, 0);
        return CreditApplication.builder()
                .id(1L)
                .applicationId("APP-1001ABCD")
                .customer(customer)
                .status("APPROVED")
                .creditScore(500)
                .cardType("PLATINUM")
                .creditLimit(new BigDecimal("40000.00"))
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private ApplicationRequest sampleRequest() {
        return ApplicationRequest.builder()
                .firstName("Gowtham")
                .lastName("Yadav")
                .email("  Gowtham@Example.COM ")
                .employmentStatus("EMPLOYED")
                .annualSalary(new BigDecimal("250000"))
                .existingCardCount(0)
                .identityDocumentType("passport")
                .identityDocumentNumber("DEMO12345")
                .build();
    }

    private Customer sampleCustomer() {
        return Customer.builder()
                .id(101L)
                .firstName("Gowtham")
                .lastName("Yadav")
                .email("gowtham@example.com")
                .employmentStatus("EMPLOYED")
                .annualSalary(new BigDecimal("250000"))
                .existingCardCount(0)
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("DEMO12345")
                .build();
    }
}
