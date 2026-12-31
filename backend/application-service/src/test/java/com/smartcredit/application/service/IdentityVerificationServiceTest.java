package com.smartcredit.application.service;

import com.smartcredit.application.dto.IdentityVerificationRequest;
import com.smartcredit.application.dto.IdentityVerificationResponse;
import com.smartcredit.application.entity.Customer;
import com.smartcredit.application.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityVerificationServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private IdentityVerificationService identityVerificationService;

    @Test
    void verifyCustomer_MatchingDetails_ReturnsVerifiedWithCustomerId() {
        Customer customer = sampleCustomer();
        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com"))
                .thenReturn(Optional.of(customer));

        IdentityVerificationRequest request = IdentityVerificationRequest.builder()
                .email("gowtham@example.com")
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("DEMO12345")
                .build();

        IdentityVerificationResponse response = identityVerificationService.verifyCustomer(request);

        assertThat(response.isVerified()).isTrue();
        assertThat(response.getCustomerId()).isEqualTo(101L);
        assertThat(response.getMessage()).isEqualTo("Customer identity verified successfully");
    }

    @Test
    void verifyCustomer_NormalizesEmailAndDocumentType() {
        Customer customer = sampleCustomer();
        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com"))
                .thenReturn(Optional.of(customer));

        IdentityVerificationRequest request = IdentityVerificationRequest.builder()
                .email("  Gowtham@Example.COM  ")
                .identityDocumentType("  passport ")
                .identityDocumentNumber("  DEMO12345  ")
                .build();

        IdentityVerificationResponse response = identityVerificationService.verifyCustomer(request);

        assertThat(response.isVerified()).isTrue();
        assertThat(response.getCustomerId()).isEqualTo(101L);
        verify(customerRepository).findByEmailIgnoreCase("gowtham@example.com");
    }

    @Test
    void verifyCustomer_UnknownEmail_ReturnsUnverifiedWithoutCustomerId() {
        when(customerRepository.findByEmailIgnoreCase("unknown@example.com"))
                .thenReturn(Optional.empty());

        IdentityVerificationRequest request = IdentityVerificationRequest.builder()
                .email("unknown@example.com")
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("DEMO12345")
                .build();

        IdentityVerificationResponse response = identityVerificationService.verifyCustomer(request);

        assertThat(response.isVerified()).isFalse();
        assertThat(response.getCustomerId()).isNull();
        assertThat(response.getMessage()).isEqualTo("Customer identity could not be verified");
    }

    @Test
    void verifyCustomer_IncorrectDocumentNumber_ReturnsUnverifiedWithoutLeakingNumber() {
        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com"))
                .thenReturn(Optional.of(sampleCustomer()));

        IdentityVerificationRequest request = IdentityVerificationRequest.builder()
                .email("gowtham@example.com")
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("WRONG999")
                .build();

        IdentityVerificationResponse response = identityVerificationService.verifyCustomer(request);

        assertThat(response.isVerified()).isFalse();
        assertThat(response.getCustomerId()).isNull();
        assertThat(response.getMessage()).doesNotContain("DEMO12345").doesNotContain("WRONG999");
    }

    @Test
    void verifyCustomer_IncorrectDocumentType_ReturnsUnverified() {
        when(customerRepository.findByEmailIgnoreCase("gowtham@example.com"))
                .thenReturn(Optional.of(sampleCustomer()));

        IdentityVerificationRequest request = IdentityVerificationRequest.builder()
                .email("gowtham@example.com")
                .identityDocumentType("DRIVING_LICENSE")
                .identityDocumentNumber("DEMO12345")
                .build();

        IdentityVerificationResponse response = identityVerificationService.verifyCustomer(request);

        assertThat(response.isVerified()).isFalse();
        assertThat(response.getCustomerId()).isNull();
    }

    private Customer sampleCustomer() {
        return Customer.builder()
                .id(101L)
                .firstName("Gowtham")
                .lastName("Yadav")
                .email("gowtham@example.com")
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("DEMO12345")
                .build();
    }
}
