package com.smartcredit.card.service;

import com.smartcredit.card.dto.ActivateCardRequest;
import com.smartcredit.card.dto.CardActivationResponse;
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

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class VirtualCardActivationService {

    private static final Logger log = LoggerFactory.getLogger(VirtualCardActivationService.class);
    private static final Pattern FOUR_DIGIT_PIN_PATTERN = Pattern.compile("^\\d{4}$");

    private final VirtualCardRepository virtualCardRepository;
    private final PasswordEncoder passwordEncoder;

    public VirtualCardActivationService(
            VirtualCardRepository virtualCardRepository,
            PasswordEncoder passwordEncoder) {
        this.virtualCardRepository = virtualCardRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CardActivationResponse activateCard(
            UUID cardId, String requestingCustomerId, ActivateCardRequest request) {
        if (cardId == null) {
            throw new IllegalArgumentException("cardId is required.");
        }
        if (requestingCustomerId == null || requestingCustomerId.isBlank()) {
            throw new UnauthorizedCardAccessException("Customer identity is required for card activation.");
        }
        if (request == null || request.getPin() == null || !FOUR_DIGIT_PIN_PATTERN.matcher(request.getPin()).matches()) {
            throw new InvalidPinException("PIN must be exactly 4 numeric digits.");
        }

        VirtualCard card = virtualCardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Virtual card not found with id: " + cardId));

        if (card.getCustomerId() == null || !card.getCustomerId().equals(requestingCustomerId.trim())) {
            throw new UnauthorizedCardAccessException("You are not authorized to activate this card.");
        }

        if (card.getCardStatus() == CardStatus.ACTIVE) {
            throw new InvalidCardOperationException("Virtual card is already active.");
        }

        if (card.getCardStatus() != CardStatus.INACTIVE) {
            throw new InvalidCardOperationException(
                    "Only INACTIVE cards can be activated. Current status: " + card.getCardStatus());
        }

        if (card.getPinHash() == null || card.getPinHash().isBlank()) {
            throw new InvalidCardOperationException("PIN must be configured before activating this card.");
        }

        if (!passwordEncoder.matches(request.getPin(), card.getPinHash())) {
            throw new InvalidPinException("Invalid PIN.");
        }

        card.setCardStatus(CardStatus.ACTIVE);
        VirtualCard saved = virtualCardRepository.save(card);

        log.info("Virtual card activated cardId={} maskedCardNumber={} status={}",
                saved.getId(), saved.getMaskedCardNumber(), saved.getCardStatus());

        return new CardActivationResponse(
                saved.getId(),
                saved.getMaskedCardNumber(),
                saved.getCardStatus(),
                Instant.now(),
                "Virtual card activated successfully."
        );
    }
}
