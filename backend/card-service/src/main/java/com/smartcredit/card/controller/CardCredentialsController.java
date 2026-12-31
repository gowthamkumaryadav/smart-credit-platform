package com.smartcredit.card.controller;

import com.smartcredit.card.dto.ApplicationCardStatusResponse;
import com.smartcredit.card.dto.ChangePinRequest;
import com.smartcredit.card.dto.ChangePinResponse;
import com.smartcredit.card.dto.ClaimCredentialsRequest;
import com.smartcredit.card.dto.ClaimCredentialsResponse;
import com.smartcredit.card.service.CardCredentialsService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API matching the SmartCredit frontend card credential and PIN onboarding contract.
 * Keeps existing /api/v1/cards/** activation and PIN endpoints completely intact.
 */
@RestController
@RequestMapping("/api/cards")
public class CardCredentialsController {

    private final CardCredentialsService cardCredentialsService;

    public CardCredentialsController(CardCredentialsService cardCredentialsService) {
        this.cardCredentialsService = cardCredentialsService;
    }

    @PostMapping("/credentials")
    public ResponseEntity<ClaimCredentialsResponse> claimCredentials(
            @Valid @RequestBody ClaimCredentialsRequest request) {
        return ResponseEntity.ok(cardCredentialsService.claimCredentials(request));
    }

    @PostMapping("/pin/change")
    public ResponseEntity<ChangePinResponse> changePin(
            @Valid @RequestBody ChangePinRequest request) {
        return ResponseEntity.ok(cardCredentialsService.changePin(request));
    }

    @GetMapping("/application/{applicationId}")
    public ResponseEntity<ApplicationCardStatusResponse> getCardStatusByApplicationId(
            @PathVariable String applicationId) {
        return ResponseEntity.ok(cardCredentialsService.getCardStatusByApplicationId(applicationId));
    }
}
