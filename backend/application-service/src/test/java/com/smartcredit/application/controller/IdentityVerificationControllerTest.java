package com.smartcredit.application.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcredit.application.dto.IdentityVerificationRequest;
import com.smartcredit.application.dto.IdentityVerificationResponse;
import com.smartcredit.application.service.IdentityVerificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IdentityVerificationController.class)
class IdentityVerificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IdentityVerificationService identityVerificationService;

    @Test
    void verifyCustomer_Verified_ReturnsOkWithCustomerIdAndNoDocumentNumber() throws Exception {
        when(identityVerificationService.verifyCustomer(any(IdentityVerificationRequest.class)))
                .thenReturn(IdentityVerificationResponse.builder()
                        .verified(true)
                        .customerId(101L)
                        .message("Customer identity verified successfully")
                        .build());

        IdentityVerificationRequest request = IdentityVerificationRequest.builder()
                .email("gowtham@example.com")
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("DEMO12345")
                .build();

        mockMvc.perform(post("/internal/customers/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.customerId").value(101))
                .andExpect(jsonPath("$.message").value("Customer identity verified successfully"))
                .andExpect(content().string(not(containsString("DEMO12345"))))
                .andExpect(content().string(not(containsString("identityDocumentNumber"))));
    }

    @Test
    void verifyCustomer_NotVerified_ReturnsOkWithoutCustomerId() throws Exception {
        when(identityVerificationService.verifyCustomer(any(IdentityVerificationRequest.class)))
                .thenReturn(IdentityVerificationResponse.builder()
                        .verified(false)
                        .customerId(null)
                        .message("Customer identity could not be verified")
                        .build());

        IdentityVerificationRequest request = IdentityVerificationRequest.builder()
                .email("gowtham@example.com")
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("WRONG999")
                .build();

        mockMvc.perform(post("/internal/customers/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(false))
                .andExpect(jsonPath("$.customerId").doesNotExist())
                .andExpect(content().string(not(containsString("WRONG999"))));
    }

    @Test
    void verifyCustomer_InvalidRequest_ReturnsBadRequest() throws Exception {
        IdentityVerificationRequest invalid = IdentityVerificationRequest.builder()
                .email("not-an-email")
                .identityDocumentType("")
                .identityDocumentNumber("")
                .build();

        mockMvc.perform(post("/internal/customers/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(identityVerificationService);
    }
}
