package com.smartcredit.application.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcredit.application.dto.ApplicationDetailsResponse;
import com.smartcredit.application.dto.ApplicationRequest;
import com.smartcredit.application.dto.ApplicationResponse;
import com.smartcredit.application.exception.CustomerIdentityConflictException;
import com.smartcredit.application.exception.ResourceNotFoundException;
import com.smartcredit.application.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApplicationController.class)
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ApplicationService applicationService;

    @Test
    void submitApplication_ValidRequest_ReturnsCreated() throws Exception {
        ApplicationResponse response = ApplicationResponse.builder()
                .applicationId("APP-1234ABCD")
                .status("PROCESSING")
                .message("Application submitted successfully")
                .build();
        when(applicationService.submitApplication(any(ApplicationRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").value("APP-1234ABCD"))
                .andExpect(jsonPath("$.status").value("PROCESSING"))
                .andExpect(jsonPath("$.message").value("Application submitted successfully"));
    }

    @Test
    void submitApplication_InvalidRequest_ReturnsBadRequest() throws Exception {
        ApplicationRequest invalid = ApplicationRequest.builder()
                .firstName("")
                .lastName("Yadav")
                .email("invalid-email")
                .employmentStatus("EMPLOYED")
                .annualSalary(BigDecimal.ZERO)
                .existingCardCount(-1)
                .identityDocumentType("PASSPORT")
                .identityDocumentNumber("DEMO12345")
                .build();

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(applicationService);
    }

    @Test
    void submitApplication_IdentityConflict_ReturnsConflict() throws Exception {
        when(applicationService.submitApplication(any(ApplicationRequest.class)))
                .thenThrow(new CustomerIdentityConflictException(
                        "A customer with this email already exists, but the provided identity document details do not match."
                ));

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isConflict());
    }

    @Test
    void getApplicationById_Found_ReturnsDetailsWithoutDocumentNumber() throws Exception {
        when(applicationService.getApplicationById("APP-1234ABCD"))
                .thenReturn(sampleDetailsResponse());

        mockMvc.perform(get("/api/applications/APP-1234ABCD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value("APP-1234ABCD"))
                .andExpect(jsonPath("$.customerId").value(101))
                .andExpect(jsonPath("$.customerName").value("Gowtham Yadav"))
                .andExpect(jsonPath("$.email").value("gowtham@example.com"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.creditScore").value(500))
                .andExpect(jsonPath("$.cardType").value("PLATINUM"))
                .andExpect(jsonPath("$.creditLimit").value(40000))
                .andExpect(content().string(not(containsString("identityDocumentNumber"))))
                .andExpect(content().string(not(containsString("DEMO12345"))));
    }

    @Test
    void getApplicationById_NotFound_Returns404() throws Exception {
        when(applicationService.getApplicationById("APP-MISSING"))
                .thenThrow(new ResourceNotFoundException("Application not found with ID: APP-MISSING"));

        mockMvc.perform(get("/api/applications/APP-MISSING"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getApplicationsByCustomerEmail_Found_ReturnsList() throws Exception {
        when(applicationService.getApplicationsByCustomerEmail("gowtham@example.com"))
                .thenReturn(List.of(sampleDetailsResponse()));

        mockMvc.perform(get("/api/applications/customer/gowtham@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].applicationId").value("APP-1234ABCD"))
                .andExpect(jsonPath("$[0].cardType").value("PLATINUM"));
    }

    @Test
    void getApplicationsByCustomerEmail_NoApplications_ReturnsEmptyList() throws Exception {
        when(applicationService.getApplicationsByCustomerEmail("gowtham@example.com"))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/applications/customer/gowtham@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getApplicationsByCustomerEmail_CustomerNotFound_Returns404() throws Exception {
        when(applicationService.getApplicationsByCustomerEmail("unknown@example.com"))
                .thenThrow(new ResourceNotFoundException("Customer not found with email: unknown@example.com"));

        mockMvc.perform(get("/api/applications/customer/unknown@example.com"))
                .andExpect(status().isNotFound());
    }

    private ApplicationDetailsResponse sampleDetailsResponse() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 31, 12, 0);
        return ApplicationDetailsResponse.builder()
                .applicationId("APP-1234ABCD")
                .customerId(101L)
                .customerName("Gowtham Yadav")
                .email("gowtham@example.com")
                .status("APPROVED")
                .creditScore(500)
                .cardType("PLATINUM")
                .creditLimit(new BigDecimal("40000"))
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private ApplicationRequest validRequest() {
        return ApplicationRequest.builder()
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
