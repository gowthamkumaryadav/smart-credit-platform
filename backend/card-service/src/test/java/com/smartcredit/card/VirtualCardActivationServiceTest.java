package com.smartcredit.card;

import com.smartcredit.card.dto.ActivateCardRequest;
import com.smartcredit.card.dto.CardActivationResponse;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.exception.CardNotFoundException;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.exception.InvalidPinException;
import com.smartcredit.card.exception.UnauthorizedCardAccessException;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.repository.VirtualCardRepository;
import com.smartcredit.card.service.VirtualCardActivationService;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VirtualCardActivationServiceTest {

    @Mock
    private VirtualCardRepository virtualCardRepository;

    private PasswordEncoder passwordEncoder;
    private VirtualCardActivationService activationService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        activationService = new VirtualCardActivationService(virtualCardRepository, passwordEncoder);
    }

    @Test
    void activateCard_validInactiveCardOwnerAndPin_activatesAndReturnsSafeResponse() {
        VirtualCard card = sampleInactiveCard("CUST-101", "4829");
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(virtualCardRepository.save(any(VirtualCard.class))).thenAnswer(inv -> inv.getArgument(0));

        ActivateCardRequest request = new ActivateCardRequest("4829");
        CardActivationResponse response = activationService.activateCard(card.getId(), "CUST-101", request);

        assertEquals(card.getId(), response.cardId());
        assertEquals("XXXX-XXXX-XXXX-7890", response.maskedCardNumber());
        assertEquals(CardStatus.ACTIVE, response.cardStatus());
        assertNotNull(response.activatedAt());

        ArgumentCaptor<VirtualCard> captor = ArgumentCaptor.forClass(VirtualCard.class);
        verify(virtualCardRepository).save(captor.capture());
        assertEquals(CardStatus.ACTIVE, captor.getValue().getCardStatus());

        assertFalse(request.toString().contains("4829"));
        assertFalse(response.toString().contains("4829"));
        assertFalse(response.toString().contains(card.getPinHash()));
    }

    @Test
    void activateCard_wrongPin_throwsInvalidPinAndDoesNotSave() {
        VirtualCard card = sampleInactiveCard("CUST-101", "4829");
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        assertThrows(InvalidPinException.class,
                () -> activationService.activateCard(card.getId(), "CUST-101", new ActivateCardRequest("9999")));
        assertEquals(CardStatus.INACTIVE, card.getCardStatus());
        verify(virtualCardRepository, never()).save(any());
    }

    @Test
    void activateCard_pinNotConfigured_throwsConflict() {
        VirtualCard card = sampleInactiveCard("CUST-101", null);
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        InvalidCardOperationException ex = assertThrows(InvalidCardOperationException.class,
                () -> activationService.activateCard(card.getId(), "CUST-101", new ActivateCardRequest("4829")));
        assertEquals("PIN must be configured before activating this card.", ex.getMessage());
        verify(virtualCardRepository, never()).save(any());
    }

    @Test
    void activateCard_alreadyActive_preventsDuplicateActivation() {
        VirtualCard card = sampleInactiveCard("CUST-101", "4829");
        card.setCardStatus(CardStatus.ACTIVE);
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        InvalidCardOperationException ex = assertThrows(InvalidCardOperationException.class,
                () -> activationService.activateCard(card.getId(), "CUST-101", new ActivateCardRequest("4829")));
        assertEquals("Virtual card is already active.", ex.getMessage());
        verify(virtualCardRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = CardStatus.class, names = {"FROZEN", "BLOCKED", "CLOSED"})
    void activateCard_nonInactiveStatus_throwsConflict(CardStatus status) {
        VirtualCard card = sampleInactiveCard("CUST-101", "4829");
        card.setCardStatus(status);
        when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        assertThrows(InvalidCardOperationException.class,
                () -> activationService.activateCard(card.getId(), "CUST-101", new ActivateCardRequest("4829")));
        verify(virtualCardRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "CUST-OTHER"})
    void activateCard_missingOrMismatchedCustomer_throwsUnauthorized(String requestingCustomerId) {
        VirtualCard card = sampleInactiveCard("CUST-101", "4829");
        if (requestingCustomerId != null && !requestingCustomerId.isBlank()) {
            when(virtualCardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        }

        assertThrows(UnauthorizedCardAccessException.class,
                () -> activationService.activateCard(card.getId(), requestingCustomerId, new ActivateCardRequest("4829")));
        verify(virtualCardRepository, never()).save(any());
    }

    @Test
    void activateCard_cardNotFound_throwsNotFound() {
        UUID missingId = UUID.randomUUID();
        when(virtualCardRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThrows(CardNotFoundException.class,
                () -> activationService.activateCard(missingId, "CUST-101", new ActivateCardRequest("4829")));
        verify(virtualCardRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"123", "12345", "12ab", "abcd", "12 4"})
    void activateCard_invalidPinFormat_throwsInvalidPin(String invalidPin) {
        UUID cardId = UUID.randomUUID();
        assertThrows(InvalidPinException.class,
                () -> activationService.activateCard(cardId, "CUST-101", new ActivateCardRequest(invalidPin)));
        verify(virtualCardRepository, never()).save(any());
    }

    private VirtualCard sampleInactiveCard(String customerId, String rawPin) {
        VirtualCard card = new VirtualCard();
        card.setId(UUID.randomUUID());
        card.setCustomerId(customerId);
        card.setApplicationId("APP-ACT-1");
        card.setCardNumber(passwordEncoder.encode("4000001234567890"));
        card.setMaskedCardNumber("XXXX-XXXX-XXXX-7890");
        card.setCardHolderName("PRIYA SHARMA");
        card.setExpiryDate(LocalDate.now().plusYears(4));
        card.setCreditLimit(new BigDecimal("150000.00"));
        card.setCardStatus(CardStatus.INACTIVE);
        if (rawPin != null) {
            card.setPinHash(passwordEncoder.encode(rawPin));
        }
        card.setCreatedAt(Instant.now());
        return card;
    }
}
