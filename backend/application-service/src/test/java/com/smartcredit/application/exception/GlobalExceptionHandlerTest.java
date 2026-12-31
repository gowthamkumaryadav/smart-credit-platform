package com.smartcredit.application.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcredit.application.controller.ApplicationController;
import com.smartcredit.application.dto.ApplicationRequest;
import com.smartcredit.application.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApplicationController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ApplicationService applicationService;

    @Test
    void validationError_ReturnsConsistent400Response() throws Exception {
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
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed for one or more fields"))
                .andExpect(jsonPath("$.path").value("/api/applications"))
                .andExpect(jsonPath("$.validationErrors.firstName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.annualSalary").exists())
                .andExpect(jsonPath("$.validationErrors.existingCardCount").exists())
                .andExpect(content().string(not(containsString("DEMO12345"))));
    }

    @Test
    void malformedJson_ReturnsConsistent400WithoutInternalDetails() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"annualSalary\": \"not-a-number\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body or invalid field value"))
                .andExpect(jsonPath("$.path").value("/api/applications"))
                .andExpect(content().string(not(containsString("Jackson"))))
                .andExpect(content().string(not(containsString("JsonParseException"))));
    }

    @Test
    void resourceNotFound_ReturnsConsistent404Response() throws Exception {
        when(applicationService.getApplicationById("APP-MISSING"))
                .thenThrow(new ResourceNotFoundException("Application not found with ID: APP-MISSING"));

        mockMvc.perform(get("/api/applications/APP-MISSING"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Application not found with ID: APP-MISSING"))
                .andExpect(jsonPath("$.path").value("/api/applications/APP-MISSING"));
    }

    @Test
    void identityConflict_ReturnsConsistent409Response() throws Exception {
        when(applicationService.submitApplication(any(ApplicationRequest.class)))
                .thenThrow(new CustomerIdentityConflictException(
                        "A customer with this email already exists, but the provided identity document details do not match."
                ));

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.path").value("/api/applications"))
                .andExpect(content().string(not(containsString("DEMO12345"))));
    }

    @Test
    void dataIntegrityViolation_Returns409WithoutSqlDetails() throws Exception {
        when(applicationService.submitApplication(any(ApplicationRequest.class)))
                .thenThrow(new DataIntegrityViolationException("ERROR: duplicate key value violates unique constraint uk_customers_email"));

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("A conflicting record already exists"))
                .andExpect(content().string(not(containsString("uk_customers_email"))))
                .andExpect(content().string(not(containsString("duplicate key"))));
    }

    @Test
    void invalidBusinessOperation_Returns400Response() throws Exception {
        when(applicationService.getApplicationById("APP-BAD"))
                .thenThrow(new IllegalArgumentException("Unsupported card decision status: UNKNOWN"));

        mockMvc.perform(get("/api/applications/APP-BAD"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Unsupported card decision status: UNKNOWN"))
                .andExpect(jsonPath("$.path").value("/api/applications/APP-BAD"));
    }

    @Test
    void unexpectedError_Returns500WithoutSensitiveDetails() throws Exception {
        when(applicationService.getApplicationById("APP-ERR"))
                .thenThrow(new RuntimeException("SQL SELECT identity_document_number FROM customers failed; doc=DEMO12345"));

        mockMvc.perform(get("/api/applications/APP-ERR"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected internal error occurred"))
                .andExpect(jsonPath("$.path").value("/api/applications/APP-ERR"))
                .andExpect(content().string(not(containsString("SQL"))))
                .andExpect(content().string(not(containsString("identity_document_number"))))
                .andExpect(content().string(not(containsString("DEMO12345"))));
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
