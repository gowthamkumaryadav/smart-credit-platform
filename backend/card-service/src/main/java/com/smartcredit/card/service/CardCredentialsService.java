package com.smartcredit.card.service;

import com.smartcredit.card.client.ApplicationServiceClient;
import com.smartcredit.card.dto.ApplicationCardStatusResponse;
import com.smartcredit.card.dto.ApplicationCustomerDetails;
import com.smartcredit.card.dto.ChangePinRequest;
import com.smartcredit.card.dto.ChangePinResponse;
import com.smartcredit.card.dto.ClaimCredentialsRequest;
import com.smartcredit.card.dto.ClaimCredentialsResponse;
import com.smartcredit.card.dto.IdentityVerificationRequest;
import com.smartcredit.card.dto.IdentityVerificationResponse;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.exception.CardNotFoundException;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.exception.InvalidPinException;
import com.smartcredit.card.exception.UnauthorizedCardAccessException;
import com.smartcredit.card.repository.VirtualCardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Handles one-time credential claiming, verified first-time PIN rotation with
 * initial-PIN invalidation, and safe masked card status queries.
 */
@Service
public class CardCredentialsService {

    private static final Logger log = LoggerFactory.getLogger(CardCredentialsService.class);
    private static final Pattern FOUR_DIGIT_PIN = Pattern.compile("^\\d{4}$");
    private static final String APPROVED_STATUS = "APPROVED";

    private final VirtualCardRepository virtualCardRepository;
    private final CardSecurityStateService cardSecurityStateService;
    private final ApplicationServiceClient applicationServiceClient;
    private final CardNumberGenerator cardNumberGenerator;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public CardCredentialsService(
            VirtualCardRepository virtualCardRepository,
            CardSecurityStateService cardSecurityStateService,
            ApplicationServiceClient applicationServiceClient,
            CardNumberGenerator cardNumberGenerator,
            PasswordEncoder passwordEncoder) {
        this.virtualCardRepository = virtualCardRepository;
        this.cardSecurityStateService = cardSecurityStateService;
        this.applicationServiceClient = applicationServiceClient;
        this.cardNumberGenerator = cardNumberGenerator;
        this.passwordEncoder = passwordEncoder;
    }

    public ClaimCredentialsResponse claimCredentials(ClaimCredentialsRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Credential claim request is required.");
        }
        String applicationId = requireText(request.getApplicationId(), "applicationId");
        String docType = requireText(request.getIdentityDocumentType(), "identityDocumentType");
        String docNumber = requireText(request.getIdentityDocumentNumber(), "identityDocumentNumber");

        VirtualCard card = virtualCardRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new CardNotFoundException(
                        "No approved virtual card found for applicationId: " + applicationId));

        if (card.isCredentialsClaimed() || card.isPinChanged()) {
            throw new InvalidCardOperationException("Initial credentials have already been claimed.");
        }

        verifyApprovedOwnership(applicationId, card.getCustomerId(), docType, docNumber);

        String usableCardNumber = cardNumberGenerator.generateFictionalCardNumber();
        String maskedCardNumber = cardNumberGenerator.maskCardNumber(usableCardNumber);
        String initialPin = generateInitialPin();

        String cardNumberHash = passwordEncoder.encode(usableCardNumber);
        String initialPinHash = passwordEncoder.encode(initialPin);

        cardSecurityStateService.claimCredentialsAtomic(
                card.getId(), cardNumberHash, maskedCardNumber, initialPinHash, Instant.now()
        );

        log.info("Issued one-time credentials for applicationId={} cardId={} maskedCardNumber={}",
                applicationId, card.getId(), maskedCardNumber);

        return new ClaimCredentialsResponse(applicationId, usableCardNumber, initialPin, maskedCardNumber);
    }

    public ChangePinResponse changePin(ChangePinRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("PIN change request is required.");
        }
        String applicationId = requireText(request.getApplicationId(), "applicationId");
        String normalizedCardNumber = normalizeCardNumber(request.getCardNumber());
        String docType = requireText(request.getIdentityDocumentType(), "identityDocumentType");
        String docNumber = requireText(request.getIdentityDocumentNumber(), "identityDocumentNumber");

        if (request.getInitialPin() == null || !FOUR_DIGIT_PIN.matcher(request.getInitialPin()).matches()) {
            throw new InvalidPinException("Initial PIN must be exactly 4 numeric digits.");
        }
        if (request.getNewPin() == null || !FOUR_DIGIT_PIN.matcher(request.getNewPin()).matches()) {
            throw new InvalidPinException("New PIN must be exactly 4 numeric digits.");
        }
        if (request.getConfirmPin() == null || !request.getNewPin().equals(request.getConfirmPin())) {
            throw new InvalidPinException("New PIN and confirmation PIN must match.");
        }
        if (request.getNewPin().equals(request.getInitialPin())) {
            throw new InvalidPinException("New PIN must be different from the initial PIN.");
        }

        VirtualCard card = virtualCardRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new CardNotFoundException(
                        "No approved virtual card found for applicationId: " + applicationId));

        if (!card.isCredentialsClaimed()) {
            throw new InvalidCardOperationException("Initial credentials have not been claimed yet.");
        }
        if (card.isPinChanged() || card.getInitialPinHash() == null || card.getInitialPinHash().isBlank()) {
            throw new InvalidCardOperationException("Initial PIN has already been changed.");
        }

        verifyApprovedOwnership(applicationId, card.getCustomerId(), docType, docNumber);

        if (card.getCardNumber() == null || !passwordEncoder.matches(normalizedCardNumber, card.getCardNumber())) {
            throw new UnauthorizedCardAccessException("Card number does not match this application.");
        }
        if (!passwordEncoder.matches(request.getInitialPin(), card.getInitialPinHash())) {
            throw new InvalidPinException("Initial PIN is incorrect.");
        }

        String newPinHash = passwordEncoder.encode(request.getNewPin());
        cardSecurityStateService.completeFirstTimePinChangeAtomic(
                card.getId(),
                applicationId,
                card.getCustomerId(),
                card.getMaskedCardNumber(),
                newPinHash,
                Instant.now()
        );

        log.info("Completed first-time PIN change for applicationId={} cardId={} maskedCardNumber={}",
                applicationId, card.getId(), card.getMaskedCardNumber());

        return new ChangePinResponse(
                applicationId,
                card.getId(),
                card.getMaskedCardNumber(),
                true,
                "PIN changed successfully."
        );
    }

    @Transactional(readOnly = true)
    public ApplicationCardStatusResponse getCardStatusByApplicationId(String applicationId) {
        String normalizedId = requireText(applicationId, "applicationId");
        VirtualCard card = virtualCardRepository.findByApplicationId(normalizedId)
                .orElseThrow(() -> new CardNotFoundException(
                        "No virtual card found for applicationId: " + normalizedId));

        return new ApplicationCardStatusResponse(
                card.getApplicationId(),
                card.getId(),
                card.getMaskedCardNumber(),
                card.getCardStatus(),
                card.getCreditLimit(),
                card.isPinChanged()
        );
    }

    private void verifyApprovedOwnership(
            String applicationId,
            String cardCustomerId,
            String docType,
            String docNumber) {
        ApplicationCustomerDetails details = applicationServiceClient.getApplicationDetails(applicationId);
        if (details.getStatus() == null || !APPROVED_STATUS.equals(details.getStatus().trim().toUpperCase(Locale.ROOT))) {
            throw new InvalidCardOperationException(
                    "Application must be APPROVED before accessing card credentials. Current status: " + details.getStatus()
            );
        }
        if (details.getEmail() == null || details.getEmail().isBlank()) {
            throw new IllegalStateException("Application details are missing customer email for identity verification.");
        }

        String applicationCustomerId = String.valueOf(details.getCustomerId());
        if (cardCustomerId == null || !cardCustomerId.equals(applicationCustomerId)) {
            throw new UnauthorizedCardAccessException("Customer does not own this card.");
        }

        IdentityVerificationResponse verification = applicationServiceClient.verifyCustomerIdentity(
                new IdentityVerificationRequest(details.getEmail().trim(), docType, docNumber)
        );
        if (!verification.isVerified() || verification.getCustomerId() == null) {
            throw new UnauthorizedCardAccessException("Customer identity verification failed.");
        }

        String verifiedCustomerId = String.valueOf(verification.getCustomerId());
        if (!verifiedCustomerId.equals(cardCustomerId)) {
            throw new UnauthorizedCardAccessException("Verified customer does not own this approved application.");
        }
    }

    private String generateInitialPin() {
        return String.format("%04d", secureRandom.nextInt(10000));
    }

    private String normalizeCardNumber(String raw) {
        String value = requireText(raw, "cardNumber").replaceAll("[\\s-]+", "");
        if (value.isBlank()) {
            throw new IllegalArgumentException("cardNumber is required.");
        }
        return value;
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }
}
