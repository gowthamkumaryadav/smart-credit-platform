package com.smartcredit.card.dto;

import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.model.CardStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.RoundingMode;
import java.util.Locale;

@Component
public class VirtualCardMapper {

    private final PasswordEncoder passwordEncoder;

    public VirtualCardMapper(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public VirtualCard toEntity(CreateVirtualCardRequest request) {
        String rawCardNumber = request.getCardNumber().trim();

        VirtualCard card = new VirtualCard();
        card.setCustomerId(request.getCustomerId().trim());
        card.setApplicationId(request.getApplicationId().trim());
        card.setCardNumber(passwordEncoder.encode(rawCardNumber));
        card.setMaskedCardNumber(maskCardNumber(rawCardNumber));
        card.setCardHolderName(request.getCardHolderName().trim().toUpperCase(Locale.ROOT));
        card.setExpiryDate(request.getExpiryDate());
        card.setCreditLimit(request.getCreditLimit().setScale(2, RoundingMode.HALF_UP));
        card.setCardStatus(CardStatus.INACTIVE);
        return card;
    }

    public VirtualCardResponse toResponse(VirtualCard card) {
        VirtualCardResponse response = new VirtualCardResponse();
        response.setId(card.getId());
        response.setCustomerId(card.getCustomerId());
        response.setApplicationId(card.getApplicationId());
        response.setMaskedCardNumber(card.getMaskedCardNumber());
        response.setCardHolderName(card.getCardHolderName());
        response.setExpiryDate(card.getExpiryDate());
        response.setCreditLimit(card.getCreditLimit());
        response.setCardStatus(card.getCardStatus());
        response.setPinSet(card.getPinHash() != null);
        response.setCreatedAt(card.getCreatedAt());
        return response;
    }

    public String maskCardNumber(String rawCardNumber) {
        if (rawCardNumber == null || rawCardNumber.length() < 4) {
            throw new IllegalArgumentException("Card number must contain at least 4 digits to mask.");
        }
        String lastFour = rawCardNumber.substring(rawCardNumber.length() - 4);
        return "XXXX-XXXX-XXXX-" + lastFour;
    }
}
