package com.smartcredit.card;

import com.smartcredit.card.controller.CardCredentialsController;
import com.smartcredit.card.dto.ApplicationCardStatusResponse;
import com.smartcredit.card.dto.ChangePinResponse;
import com.smartcredit.card.dto.ClaimCredentialsResponse;
import com.smartcredit.card.exception.CardNotFoundException;
import com.smartcredit.card.exception.GlobalExceptionHandler;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.service.CardCredentialsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CardCredentialsController.class)
@Import(GlobalExceptionHandler.class)
class CardCredentialsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardCredentialsService cardCredentialsService;

    @Test
    void claimCredentials_returns200WithOneTimeCredentials() throws Exception {
        when(cardCredentialsService.claimCredentials(any()))
                .thenReturn(new ClaimCredentialsResponse("APP-101", "4000001234567890", "4821", "XXXX-XXXX-XXXX-7890"));

        mockMvc.perform(post("/api/cards/credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicationId": "APP-101",
                                  "identityDocumentType": "PASSPORT",
                                  "identityDocumentNumber": "DEMO12345"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value("APP-101"))
                .andExpect(jsonPath("$.cardNumber").value("4000001234567890"))
                .andExpect(jsonPath("$.initialPin").value("4821"))
                .andExpect(jsonPath("$.maskedCardNumber").value("XXXX-XXXX-XXXX-7890"));
    }

    @Test
    void claimCredentials_duplicate_returns409() throws Exception {
        when(cardCredentialsService.claimCredentials(any()))
                .thenThrow(new InvalidCardOperationException("Initial credentials have already been claimed."));

        mockMvc.perform(post("/api/cards/credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicationId": "APP-DUP",
                                  "identityDocumentType": "PASSPORT",
                                  "identityDocumentNumber": "DEMO12345"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Initial credentials have already been claimed."));
    }

    @Test
    void changePin_validRequest_returns200() throws Exception {
        UUID cardId = UUID.randomUUID();
        when(cardCredentialsService.changePin(any()))
                .thenReturn(new ChangePinResponse("APP-101", cardId, "XXXX-XXXX-XXXX-7890", true, "PIN changed successfully."));

        mockMvc.perform(post("/api/cards/pin/change")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicationId": "APP-101",
                                  "cardNumber": "4000001234567890",
                                  "identityDocumentType": "PASSPORT",
                                  "identityDocumentNumber": "DEMO12345",
                                  "initialPin": "4821",
                                  "newPin": "9012",
                                  "confirmPin": "9012"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value("APP-101"))
                .andExpect(jsonPath("$.cardId").value(cardId.toString()))
                .andExpect(jsonPath("$.pinChanged").value(true));
    }

    @Test
    void changePin_invalidPinFormat_returns400() throws Exception {
        mockMvc.perform(post("/api/cards/pin/change")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicationId": "APP-101",
                                  "cardNumber": "4000001234567890",
                                  "identityDocumentType": "PASSPORT",
                                  "identityDocumentNumber": "DEMO12345",
                                  "initialPin": "4821",
                                  "newPin": "12",
                                  "confirmPin": "12"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPin").exists());
    }

    @Test
    void getCardStatus_returnsSafeFieldsOnly() throws Exception {
        UUID cardId = UUID.randomUUID();
        when(cardCredentialsService.getCardStatusByApplicationId("APP-101"))
                .thenReturn(new ApplicationCardStatusResponse(
                        "APP-101", cardId, "XXXX-XXXX-XXXX-7890", CardStatus.INACTIVE, new BigDecimal("40000.00"), true
                ));

        mockMvc.perform(get("/api/cards/application/APP-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value("APP-101"))
                .andExpect(jsonPath("$.cardId").value(cardId.toString()))
                .andExpect(jsonPath("$.maskedCardNumber").value("XXXX-XXXX-XXXX-7890"))
                .andExpect(jsonPath("$.cardStatus").value("INACTIVE"))
                .andExpect(jsonPath("$.creditLimit").value(40000.00))
                .andExpect(jsonPath("$.pinChanged").value(true))
                .andExpect(jsonPath("$.cardNumber").doesNotExist())
                .andExpect(jsonPath("$.pinHash").doesNotExist())
                .andExpect(jsonPath("$.initialPin").doesNotExist());
    }

    @Test
    void getCardStatus_notFound_returns404() throws Exception {
        when(cardCredentialsService.getCardStatusByApplicationId("APP-404"))
                .thenThrow(new CardNotFoundException("No virtual card found for applicationId: APP-404"));

        mockMvc.perform(get("/api/cards/application/APP-404"))
                .andExpect(status().isNotFound());
    }
}
