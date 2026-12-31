package com.smartcredit.card;

import com.smartcredit.card.client.ApplicationServiceClient;
import com.smartcredit.card.dto.ApplicationCardStatusResponse;
import com.smartcredit.card.dto.ApplicationCustomerDetails;
import com.smartcredit.card.dto.ChangePinRequest;
import com.smartcredit.card.dto.ChangePinResponse;
import com.smartcredit.card.dto.ClaimCredentialsRequest;
import com.smartcredit.card.dto.ClaimCredentialsResponse;
import com.smartcredit.card.dto.IdentityVerificationRequest;
import com.smartcredit.card.dto.IdentityVerificationResponse;
import com.smartcredit.card.entity.CardSecurityAudit;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.exception.CardNotFoundException;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.exception.InvalidPinException;
import com.smartcredit.card.exception.UnauthorizedCardAccessException;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.repository.CardSecurityAuditRepository;
import com.smartcredit.card.repository.VirtualCardRepository;
import com.smartcredit.card.service.CardCredentialsService;
import com.smartcredit.card.service.CardNumberGenerator;
import com.smartcredit.card.service.CardSecurityStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardCredentialsServiceTest {

    @Mock
    private VirtualCardRepository virtualCardRepository;

    @Mock
    private CardSecurityAuditRepository auditRepository;

    @Mock
    private ApplicationServiceClient applicationServiceClient;

    private PasswordEncoder passwordEncoder;
    private CardNumberGenerator cardNumberGenerator;
    private CardCredentialsService service;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        cardNumberGenerator = new CardNumberGenerator();
        CardSecurityStateService stateService = new CardSecurityStateService(virtualCardRepository, auditRepository);
        service = new CardCredentialsService(
                virtualCardRepository,
                stateService,
                applicationServiceClient,
                cardNumberGenerator,
                passwordEncoder
        );
    }

    @Test
    void claimCredentials_validApprovedOwner_storesBcryptHashesAndReturnsOneTimeCredentials() {
        VirtualCard card = sampleCard("APP-101", "101", false, false);
        mockApprovedVerification("APP-101", 101L, "priya@example.com", 101L, true);
        when(virtualCardRepository.findByApplicationId("APP-101")).thenReturn(Optional.of(card));
        when(virtualCardRepository.claimCredentialsAtomically(eq(card.getId()), any(), any(), any(), any(Instant.class)))
                .thenReturn(1);

        ClaimCredentialsResponse response = service.claimCredentials(
                new ClaimCredentialsRequest("APP-101", "PASSPORT", "DEMO12345")
        );

        assertEquals("APP-101", response.getApplicationId());
        assertTrue(cardNumberGenerator.isValidLuhn(response.getCardNumber()));
        assertTrue(response.getInitialPin().matches("^\\d{4}$"));
        assertEquals(cardNumberGenerator.maskCardNumber(response.getCardNumber()), response.getMaskedCardNumber());

        ArgumentCaptor<String> cardHashCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> pinHashCaptor = ArgumentCaptor.forClass(String.class);
        verify(virtualCardRepository).claimCredentialsAtomically(
                eq(card.getId()),
                cardHashCaptor.capture(),
                eq(response.getMaskedCardNumber()),
                pinHashCaptor.capture(),
                any(Instant.class)
        );
        assertNotEquals(response.getCardNumber(), cardHashCaptor.getValue());
        assertTrue(passwordEncoder.matches(response.getCardNumber(), cardHashCaptor.getValue()));
        assertNotEquals(response.getInitialPin(), pinHashCaptor.getValue());
        assertTrue(passwordEncoder.matches(response.getInitialPin(), pinHashCaptor.getValue()));
    }

    @Test
    void claimCredentials_alreadyClaimed_throwsConflictWithoutCallingApplicationService() {
        VirtualCard card = sampleCard("APP-DUP", "101", true, false);
        when(virtualCardRepository.findByApplicationId("APP-DUP")).thenReturn(Optional.of(card));

        assertThrows(InvalidCardOperationException.class, () ->
                service.claimCredentials(new ClaimCredentialsRequest("APP-DUP", "PASSPORT", "DEMO12345")));
        verifyNoInteractions(applicationServiceClient);
        verify(virtualCardRepository, never()).claimCredentialsAtomically(any(), any(), any(), any(), any());
    }

    @Test
    void claimCredentials_concurrentRace_throwsConflict() {
        VirtualCard card = sampleCard("APP-RACE", "101", false, false);
        mockApprovedVerification("APP-RACE", 101L, "priya@example.com", 101L, true);
        when(virtualCardRepository.findByApplicationId("APP-RACE")).thenReturn(Optional.of(card));
        when(virtualCardRepository.claimCredentialsAtomically(eq(card.getId()), any(), any(), any(), any(Instant.class)))
                .thenReturn(0);

        assertThrows(InvalidCardOperationException.class, () ->
                service.claimCredentials(new ClaimCredentialsRequest("APP-RACE", "PASSPORT", "DEMO12345")));
    }

    @Test
    void claimCredentials_identityMismatch_throwsForbidden() {
        VirtualCard card = sampleCard("APP-IDFAIL", "101", false, false);
        mockApprovedVerification("APP-IDFAIL", 101L, "priya@example.com", null, false);
        when(virtualCardRepository.findByApplicationId("APP-IDFAIL")).thenReturn(Optional.of(card));

        assertThrows(UnauthorizedCardAccessException.class, () ->
                service.claimCredentials(new ClaimCredentialsRequest("APP-IDFAIL", "PASSPORT", "WRONG123")));
        verify(virtualCardRepository, never()).claimCredentialsAtomically(any(), any(), any(), any(), any());
    }

    @Test
    void claimCredentials_differentOwnerVerified_throwsForbidden() {
        VirtualCard card = sampleCard("APP-OWNER", "101", false, false);
        mockApprovedVerification("APP-OWNER", 101L, "priya@example.com", 202L, true);
        when(virtualCardRepository.findByApplicationId("APP-OWNER")).thenReturn(Optional.of(card));

        assertThrows(UnauthorizedCardAccessException.class, () ->
                service.claimCredentials(new ClaimCredentialsRequest("APP-OWNER", "PASSPORT", "DEMO12345")));
        verify(virtualCardRepository, never()).claimCredentialsAtomically(any(), any(), any(), any(), any());
    }

    @Test
    void claimCredentials_applicationNotApproved_throwsConflict() {
        VirtualCard card = sampleCard("APP-PENDING", "101", false, false);
        when(virtualCardRepository.findByApplicationId("APP-PENDING")).thenReturn(Optional.of(card));
        when(applicationServiceClient.getApplicationDetails("APP-PENDING"))
                .thenReturn(new ApplicationCustomerDetails("APP-PENDING", 101L, "Priya", "priya@example.com", "PENDING_APPROVAL"));

        assertThrows(InvalidCardOperationException.class, () ->
                service.claimCredentials(new ClaimCredentialsRequest("APP-PENDING", "PASSPORT", "DEMO12345")));
        verify(virtualCardRepository, never()).claimCredentialsAtomically(any(), any(), any(), any(), any());
    }

    @Test
    void claimCredentials_cardNotFound_throwsNotFound() {
        when(virtualCardRepository.findByApplicationId("APP-MISSING")).thenReturn(Optional.empty());

        assertThrows(CardNotFoundException.class, () ->
                service.claimCredentials(new ClaimCredentialsRequest("APP-MISSING", "PASSPORT", "DEMO12345")));
    }

    @Test
    void changePin_validRequest_hashesNewPinInvalidatesInitialPinAndWritesAudit() {
        String rawCard = "4000001234567890";
        VirtualCard card = sampleCard("APP-PIN1", "101", true, false);
        card.setCardNumber(passwordEncoder.encode(rawCard));
        card.setMaskedCardNumber("XXXX-XXXX-XXXX-7890");
        card.setInitialPinHash(passwordEncoder.encode("4321"));

        mockApprovedVerification("APP-PIN1", 101L, "priya@example.com", 101L, true);
        when(virtualCardRepository.findByApplicationId("APP-PIN1")).thenReturn(Optional.of(card));
        when(virtualCardRepository.changeInitialPinAtomically(eq(card.getId()), any(), any(Instant.class)))
                .thenReturn(1);

        ChangePinRequest req = samplePinRequest("APP-PIN1", "4000-0012-3456-7890", "4321", "8910", "8910");
        ChangePinResponse response = service.changePin(req);

        assertEquals("APP-PIN1", response.getApplicationId());
        assertEquals(card.getId(), response.getCardId());
        assertEquals("XXXX-XXXX-XXXX-7890", response.getMaskedCardNumber());
        assertTrue(response.isPinChanged());

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(virtualCardRepository).changeInitialPinAtomically(eq(card.getId()), hashCaptor.capture(), any(Instant.class));
        assertTrue(passwordEncoder.matches("8910", hashCaptor.getValue()));
        assertFalse(passwordEncoder.matches("4321", hashCaptor.getValue()));

        ArgumentCaptor<CardSecurityAudit> auditCaptor = ArgumentCaptor.forClass(CardSecurityAudit.class);
        verify(auditRepository).save(auditCaptor.capture());
        CardSecurityAudit audit = auditCaptor.getValue();
        assertEquals("PIN_CHANGED", audit.getAction());
        assertEquals("APP-PIN1", audit.getApplicationId());
        assertEquals("101", audit.getCustomerId());
        assertEquals(card.getId(), audit.getCardId());
        assertFalse(audit.getDetails().contains("8910"));
        assertFalse(audit.getDetails().contains("4321"));
    }

    @Test
    void changePin_validationErrors_throwInvalidPin() {
        assertThrows(InvalidPinException.class, () ->
                service.changePin(samplePinRequest("APP-1", "4000001234567890", "1234", "5678", "9999")));
        assertThrows(InvalidPinException.class, () ->
                service.changePin(samplePinRequest("APP-1", "4000001234567890", "1234", "1234", "1234")));
        assertThrows(InvalidPinException.class, () ->
                service.changePin(samplePinRequest("APP-1", "4000001234567890", "1234", "12ab", "12ab")));
        verifyNoInteractions(virtualCardRepository, auditRepository);
    }

    @Test
    void changePin_incorrectInitialPin_throwsInvalidPinWithoutUpdatingOrAuditing() {
        String rawCard = "4000001234567890";
        VirtualCard card = sampleCard("APP-BADPIN", "101", true, false);
        card.setCardNumber(passwordEncoder.encode(rawCard));
        card.setInitialPinHash(passwordEncoder.encode("4321"));

        mockApprovedVerification("APP-BADPIN", 101L, "priya@example.com", 101L, true);
        when(virtualCardRepository.findByApplicationId("APP-BADPIN")).thenReturn(Optional.of(card));

        assertThrows(InvalidPinException.class, () ->
                service.changePin(samplePinRequest("APP-BADPIN", rawCard, "0000", "8910", "8910")));
        verify(virtualCardRepository, never()).changeInitialPinAtomically(any(), any(), any());
        verifyNoInteractions(auditRepository);
    }

    @Test
    void changePin_wrongCardNumber_throwsForbidden() {
        VirtualCard card = sampleCard("APP-BADCARD", "101", true, false);
        card.setCardNumber(passwordEncoder.encode("4000001234567890"));
        card.setInitialPinHash(passwordEncoder.encode("4321"));

        mockApprovedVerification("APP-BADCARD", 101L, "priya@example.com", 101L, true);
        when(virtualCardRepository.findByApplicationId("APP-BADCARD")).thenReturn(Optional.of(card));

        assertThrows(UnauthorizedCardAccessException.class, () ->
                service.changePin(samplePinRequest("APP-BADCARD", "4000009999999999", "4321", "8910", "8910")));
        verify(virtualCardRepository, never()).changeInitialPinAtomically(any(), any(), any());
        verifyNoInteractions(auditRepository);
    }

    @Test
    void changePin_notClaimedOrAlreadyChanged_throwsConflict() {
        VirtualCard notClaimed = sampleCard("APP-UNCLAIMED", "101", false, false);
        when(virtualCardRepository.findByApplicationId("APP-UNCLAIMED")).thenReturn(Optional.of(notClaimed));
        assertThrows(InvalidCardOperationException.class, () ->
                service.changePin(samplePinRequest("APP-UNCLAIMED", "4000001234567890", "4321", "8910", "8910")));

        VirtualCard alreadyChanged = sampleCard("APP-DONE", "101", true, true);
        when(virtualCardRepository.findByApplicationId("APP-DONE")).thenReturn(Optional.of(alreadyChanged));
        assertThrows(InvalidCardOperationException.class, () ->
                service.changePin(samplePinRequest("APP-DONE", "4000001234567890", "4321", "8910", "8910")));

        verifyNoInteractions(auditRepository);
    }

    @Test
    void changePin_concurrentRace_throwsConflictAndSkipsAudit() {
        String rawCard = "4000001234567890";
        VirtualCard card = sampleCard("APP-PINRACE", "101", true, false);
        card.setCardNumber(passwordEncoder.encode(rawCard));
        card.setInitialPinHash(passwordEncoder.encode("4321"));

        mockApprovedVerification("APP-PINRACE", 101L, "priya@example.com", 101L, true);
        when(virtualCardRepository.findByApplicationId("APP-PINRACE")).thenReturn(Optional.of(card));
        when(virtualCardRepository.changeInitialPinAtomically(eq(card.getId()), any(), any(Instant.class)))
                .thenReturn(0);

        assertThrows(InvalidCardOperationException.class, () ->
                service.changePin(samplePinRequest("APP-PINRACE", rawCard, "4321", "8910", "8910")));
        verifyNoInteractions(auditRepository);
    }

    @Test
    void getCardStatusByApplicationId_returnsSafeMaskedDetails() {
        VirtualCard card = sampleCard("APP-STATUS", "101", true, true);
        card.setCardNumber("$2a$10$secretHash");
        card.setPinHash("$2a$10$secretPinHash");
        card.setMaskedCardNumber("XXXX-XXXX-XXXX-4242");
        card.setCardStatus(CardStatus.INACTIVE);
        card.setCreditLimit(new BigDecimal("40000.00"));

        when(virtualCardRepository.findByApplicationId("APP-STATUS")).thenReturn(Optional.of(card));

        ApplicationCardStatusResponse status = service.getCardStatusByApplicationId("APP-STATUS");

        assertEquals("APP-STATUS", status.getApplicationId());
        assertEquals(card.getId(), status.getCardId());
        assertEquals("XXXX-XXXX-XXXX-4242", status.getMaskedCardNumber());
        assertEquals(CardStatus.INACTIVE, status.getCardStatus());
        assertEquals(new BigDecimal("40000.00"), status.getCreditLimit());
        assertTrue(status.isPinChanged());
    }

    @Test
    void getCardStatusByApplicationId_missingCard_throwsNotFound() {
        when(virtualCardRepository.findByApplicationId("APP-NONE")).thenReturn(Optional.empty());
        assertThrows(CardNotFoundException.class, () -> service.getCardStatusByApplicationId("APP-NONE"));
    }

    private void mockApprovedVerification(
            String appId, Long ownerId, String email, Long verifiedId, boolean verified) {
        when(applicationServiceClient.getApplicationDetails(appId))
                .thenReturn(new ApplicationCustomerDetails(appId, ownerId, "Priya Sharma", email, "APPROVED"));
        when(applicationServiceClient.verifyCustomerIdentity(any(IdentityVerificationRequest.class)))
                .thenReturn(new IdentityVerificationResponse(verified, verifiedId, verified ? "Verified" : "Failed"));
    }

    private VirtualCard sampleCard(String appId, String customerId, boolean claimed, boolean pinChanged) {
        VirtualCard card = new VirtualCard();
        card.setId(UUID.randomUUID());
        card.setApplicationId(appId);
        card.setCustomerId(customerId);
        card.setCardNumber("$2a$10$initialPlaceholder");
        card.setMaskedCardNumber("XXXX-XXXX-XXXX-1111");
        card.setCardHolderName("PRIYA SHARMA");
        card.setCreditLimit(new BigDecimal("40000.00"));
        card.setCardStatus(CardStatus.INACTIVE);
        card.setCredentialsClaimed(claimed);
        card.setPinChanged(pinChanged);
        return card;
    }

    private ChangePinRequest samplePinRequest(
            String appId, String cardNumber, String initialPin, String newPin, String confirmPin) {
        ChangePinRequest req = new ChangePinRequest();
        req.setApplicationId(appId);
        req.setCardNumber(cardNumber);
        req.setIdentityDocumentType("PASSPORT");
        req.setIdentityDocumentNumber("DEMO12345");
        req.setInitialPin(initialPin);
        req.setNewPin(newPin);
        req.setConfirmPin(confirmPin);
        return req;
    }
}
