package com.smartcredit.application.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcredit.application.dto.ApplicationRequest;
import com.smartcredit.application.dto.ApplicationResponse;
import com.smartcredit.application.exception.CustomerIdentityConflictException;
import com.smartcredit.application.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
