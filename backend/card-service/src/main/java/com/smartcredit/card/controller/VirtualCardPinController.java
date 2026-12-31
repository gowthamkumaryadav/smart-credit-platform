package com.smartcredit.card.controller;

import com.smartcredit.card.dto.PinSetupResponse;
import com.smartcredit.card.dto.SetupPinRequest;
import com.smartcredit.card.service.VirtualCardPinService;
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
public class VirtualCardPinController {

    private final VirtualCardPinService virtualCardPinService;

    public VirtualCardPinController(VirtualCardPinService virtualCardPinService) {
        this.virtualCardPinService = virtualCardPinService;
    }

    @PostMapping("/{cardId}/pin")
    public ResponseEntity<PinSetupResponse> setupPin(
            @PathVariable UUID cardId,
            @RequestHeader("X-Customer-Id") String customerId,
            @Valid @RequestBody SetupPinRequest request) {
        PinSetupResponse response = virtualCardPinService.setupPin(cardId, customerId, request);
        return ResponseEntity.ok(response);
    }
}
