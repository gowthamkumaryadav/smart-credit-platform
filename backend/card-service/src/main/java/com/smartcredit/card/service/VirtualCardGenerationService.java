package com.smartcredit.card.service;

import com.smartcredit.card.dto.GenerateVirtualCardRequest;
import com.smartcredit.card.dto.VirtualCardMapper;
import com.smartcredit.card.dto.VirtualCardResponse;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.repository.VirtualCardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class VirtualCardGenerationService {

    private static final Logger log = LoggerFactory.getLogger(VirtualCardGenerationService.class);

    private final VirtualCardRepository virtualCardRepository;
    private final CardNumberGenerator cardNumberGenerator;
    private final PasswordEncoder passwordEncoder;
    private final VirtualCardMapper virtualCardMapper;
    private final int validityYears;

    public VirtualCardGenerationService(
            VirtualCardRepository virtualCardRepository,
            CardNumberGenerator cardNumberGenerator,
            PasswordEncoder passwordEncoder,
            VirtualCardMapper virtualCardMapper,
            @Value("${app.card.validity-years:4}") int validityYears) {
        this.virtualCardRepository = virtualCardRepository;
        this.cardNumberGenerator = cardNumberGenerator;
        this.passwordEncoder = passwordEncoder;
        this.virtualCardMapper = virtualCardMapper;
        this.validityYears = validityYears;
    }

    @Transactional
    public VirtualCardResponse generateVirtualCard(GenerateVirtualCardRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Card generation request is required.");
        }
        if (request.getApplicationId() == null || request.getApplicationId().isBlank()) {
            throw new IllegalArgumentException("applicationId is required.");
        }
        if (request.getCustomerId() == null || request.getCustomerId().isBlank()) {
            throw new IllegalArgumentException("customerId is required.");
        }
        if (request.getCardHolderName() == null || request.getCardHolderName().isBlank()) {
            throw new IllegalArgumentException("cardHolderName is required.");
        }
        if (request.getCreditLimit() == null || request.getCreditLimit().signum() <= 0) {
            throw new IllegalArgumentException("creditLimit must be greater than zero.");
        }

        String applicationId = request.getApplicationId().trim();
        Optional<VirtualCard> existing = virtualCardRepository.findByApplicationId(applicationId);
        if (existing.isPresent()) {
            log.info("Virtual card already exists for applicationId={}; returning existing masked card",
                    applicationId);
            return virtualCardMapper.toResponse(existing.get());
        }

        String rawCardNumber = cardNumberGenerator.generateFictionalCardNumber();
        String maskedCardNumber = cardNumberGenerator.maskCardNumber(rawCardNumber);

        VirtualCard card = new VirtualCard();
        card.setCustomerId(request.getCustomerId().trim());
        card.setApplicationId(applicationId);
        card.setCardNumber(passwordEncoder.encode(rawCardNumber));
        card.setMaskedCardNumber(maskedCardNumber);
        card.setCardHolderName(request.getCardHolderName().trim().toUpperCase(Locale.ROOT));
        card.setExpiryDate(cardNumberGenerator.calculateExpiryDate(validityYears));
        card.setCreditLimit(request.getCreditLimit().setScale(2, RoundingMode.HALF_UP));
        card.setCardStatus(CardStatus.INACTIVE);

        VirtualCard saved = virtualCardRepository.save(card);
        log.info("Generated virtual card id={} applicationId={} maskedCardNumber={} status={}",
                saved.getId(), saved.getApplicationId(), saved.getMaskedCardNumber(), saved.getCardStatus());

        return virtualCardMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Optional<VirtualCardResponse> getById(UUID id) {
        return virtualCardRepository.findById(id).map(virtualCardMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Optional<VirtualCardResponse> getByApplicationId(String applicationId) {
        return virtualCardRepository.findByApplicationId(applicationId).map(virtualCardMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<VirtualCardResponse> getByCustomerId(String customerId) {
        return virtualCardRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(virtualCardMapper::toResponse)
                .toList();
    }
}
