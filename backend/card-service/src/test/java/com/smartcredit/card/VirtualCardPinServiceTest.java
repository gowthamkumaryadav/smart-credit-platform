package com.smartcredit.card;

import com.smartcredit.card.dto.PinSetupResponse;
import com.smartcredit.card.dto.SetupPinRequest;
import com.smartcredit.card.dto.VirtualCardMapper;
import com.smartcredit.card.dto.VirtualCardResponse;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.exception.CardNotFoundException;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.exception.InvalidPinException;
import com.smartcredit.card.exception.UnauthorizedCardAccessException;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.repository.VirtualCardRepository;
import com.smartcredit.card.service.VirtualCardPinService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VirtualCardPinServiceTest {

    @Mock
    private VirtualCardRepository virtualCardRepository;

    private PasswordEncoder passwordEncoder;
    private VirtualCardPinService pinService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        pinService = new VirtualCardPinService(virtualCardRepository, passwordEncoder);
    }

    @Test
    void setupPin_validInactiveCardAndOwner_hashesPinWithBcryptAndReturnsSafeResponse() {
        VirtualCard card = sampleInactiveCard("CUST-101");
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(virtualCardRepository.save(any(VirtualCard.class))).thenAnswer(inv -> inv.getArgument(0));

        SetupPinRequest request = new SetupPinRequest("4829");
        PinSetupResponse response = pinService.setupPin(card.getId(), "CUST-101", request);

        assertEquals(card.getId(), response.cardId());
        assertEquals("XXXX-XXXX-XXXX-7890", response.maskedCardNumber());
        assertEquals(CardStatus.INACTIVE, response.cardStatus());
        assertTrue(response.pinSet());

        ArgumentCaptor<VirtualCard> captor = ArgumentCaptor.forClass(VirtualCard.class);
        verify(virtualCardRepository).save(captor.capture());
        VirtualCard saved = captor.getValue();

        assertNotEquals("4829", saved.getPinHash());
        assertTrue(saved.getPinHash().startsWith("$2"));
        assertTrue(passwordEncoder.matches("4829", saved.getPinHash()));
        assertFalse(saved.toString().contains("4829"));
        assertFalse(saved.toString().contains(saved.getPinHash()));
        assertFalse(request.toString().contains("4829"));
        assertFalse(response.toString().contains("4829"));
        assertFalse(response.toString().contains(saved.getPinHash()));
    }

    @Test
    void setupPin_cardNotFound_throwsNotFound() {
        UUID missingId = UUID.randomUUID();
        when(virtualCardRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThrows(CardNotFoundException.class,
                () -> pinService.setupPin(missingId, "CUST-101", new SetupPinRequest("1234")));
        verify(virtualCardRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "CUST-OTHER"})
    void setupPin_missingOrMismatchedCustomer_throwsUnauthorized(String requestingCustomerId) {
        VirtualCard card = sampleInactiveCard("CUST-101");
        if (requestingCustomerId != null && !requestingCustomerId.isBlank()) {
            when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        }

        assertThrows(UnauthorizedCardAccessException.class,
                () -> pinService.setupPin(card.getId(), requestingCustomerId, new SetupPinRequest("1234")));
        verify(virtualCardRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = CardStatus.class, names = {"ACTIVE", "FROZEN", "BLOCKED", "CLOSED"})
    void setupPin_nonInactiveCard_throwsConflict(CardStatus status) {
        VirtualCard card = sampleInactiveCard("CUST-101");
        card.setCardStatus(status);
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        assertThrows(InvalidCardOperationException.class,
                () -> pinService.setupPin(card.getId(), "CUST-101", new SetupPinRequest("1234")));
        verify(virtualCardRepository, never()).save(any());
    }

    @Test
    void setupPin_alreadyConfiguredPin_throwsConflict() {
        VirtualCard card = sampleInactiveCard("CUST-101");
        card.setPinHash(passwordEncoder.encode("1111"));
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        assertThrows(InvalidCardOperationException.class,
                () -> pinService.setupPin(card.getId(), "CUST-101", new SetupPinRequest("2222")));
        verify(virtualCardRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"123", "12345", "12ab", "abcd", "12 4", "-123"})
    void setupPin_invalidPinFormat_throwsInvalidPin(String invalidPin) {
        UUID cardId = UUID.randomUUID();
        assertThrows(InvalidPinException.class,
                () -> pinService.setupPin(cardId, "CUST-101", new SetupPinRequest(invalidPin)));
        verify(virtualCardRepository, never()).save(any());
    }

    @Test
    void mapperToResponse_setsPinSetFlagWithoutExposingHash() {
        VirtualCardMapper mapper = new VirtualCardMapper(passwordEncoder);
        VirtualCard card = sampleInactiveCard("CUST-101");

        VirtualCardResponse beforePin = mapper.toResponse(card);
        assertFalse(beforePin.isPinSet());

        card.setPinHash(passwordEncoder.encode("9012"));
        VirtualCardResponse afterPin = mapper.toResponse(card);
        assertTrue(afterPin.isPinSet());
    }

    private VirtualCard sampleInactiveCard(String customerId) {
        VirtualCard card = new VirtualCard();
        card.setId(UUID.randomUUID());
        card.setCustomerId(customerId);
        card.setApplicationId("APP-PIN-1");
        card.setCardNumber(passwordEncoder.encode("4000001234567890"));
        card.setMaskedCardNumber("XXXX-XXXX-XXXX-7890");
        card.setCardHolderName("PRIYA SHARMA");
        card.setExpiryDate(LocalDate.now().plusYears(4));
        card.setCreditLimit(new BigDecimal("150000.00"));
        card.setCardStatus(CardStatus.INACTIVE);
        card.setCreatedAt(Instant.now());
        return card;
    }
}
