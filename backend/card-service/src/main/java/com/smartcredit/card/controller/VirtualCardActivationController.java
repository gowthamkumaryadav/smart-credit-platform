package com.smartcredit.card.controller;

import com.smartcredit.card.dto.ActivateCardRequest;
import com.smartcredit.card.dto.CardActivationResponse;
import com.smartcredit.card.service.VirtualCardActivationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cards")
public class VirtualCardActivationController {

    private final VirtualCardActivationService virtualCardActivationService;

    public VirtualCardActivationController(VirtualCardActivationService virtualCardActivationService) {
        this.virtualCardActivationService = virtualCardActivationService;
    }

    @PostMapping("/{cardId}/activate")
    public ResponseEntity<CardActivationResponse> activateCard(
            @PathVariable UUID cardId,
            @RequestHeader("X-Customer-Id") String customerId,
            @Valid @RequestBody ActivateCardRequest request) {
        CardActivationResponse response = virtualCardActivationService.activateCard(cardId, customerId, request);
        return ResponseEntity.ok(response);
    }
}
