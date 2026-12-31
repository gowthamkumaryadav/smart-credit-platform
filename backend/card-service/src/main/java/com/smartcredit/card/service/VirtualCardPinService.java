package com.smartcredit.card.service;

import com.smartcredit.card.dto.PinSetupResponse;
import com.smartcredit.card.dto.SetupPinRequest;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.exception.CardNotFoundException;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.exception.InvalidPinException;
import com.smartcredit.card.exception.UnauthorizedCardAccessException;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.repository.VirtualCardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class VirtualCardPinService {

    private static final Logger log = LoggerFactory.getLogger(VirtualCardPinService.class);
    private static final Pattern FOUR_DIGIT_PIN_PATTERN = Pattern.compile("^\\d{4}$");

    private final VirtualCardRepository virtualCardRepository;
    private final PasswordEncoder passwordEncoder;

    public VirtualCardPinService(
            VirtualCardRepository virtualCardRepository,
            PasswordEncoder passwordEncoder) {
        this.virtualCardRepository = virtualCardRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public PinSetupResponse setupPin(
            UUID cardId, String requestingCustomerId, SetupPinRequest request) {
        if (cardId == null) {
            throw new IllegalArgumentException("cardId is required.");
        }
        if (requestingCustomerId == null || requestingCustomerId.isBlank()) {
            throw new UnauthorizedCardAccessException("Customer identity is required for PIN setup.");
        }
        if (request == null || request.getPin() == null || !FOUR_DIGIT_PIN_PATTERN.matcher(request.getPin()).matches()) {
            throw new InvalidPinException("PIN must be exactly 4 numeric digits.");
        }

        VirtualCard card = virtualCardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Virtual card not found with id: " + cardId));

        if (card.getCustomerId() == null || !card.getCustomerId().equals(requestingCustomerId.trim())) {
            throw new UnauthorizedCardAccessException("You are not authorized to set a PIN for this card.");
        }

        if (card.getCardStatus() != CardStatus.INACTIVE) {
            throw new InvalidCardOperationException(
                    "PIN setup is allowed only for INACTIVE cards. Current status: " + card.getCardStatus());
        }

        if (card.getPinHash() != null) {
            throw new InvalidCardOperationException("PIN has already been set for this card.");
        }

        // Hash PIN with BCrypt; never persist or log the plaintext PIN or resulting hash.
        card.setPinHash(passwordEncoder.encode(request.getPin()));
        VirtualCard saved = virtualCardRepository.save(card);

        log.info("Secure PIN configured for cardId={} maskedCardNumber={}",
                saved.getId(), saved.getMaskedCardNumber());

        return new PinSetupResponse(
                saved.getId(),
                saved.getMaskedCardNumber(),
                saved.getCardStatus(),
                true,
                "PIN set successfully."
        );
    }
}
