package com.smartcredit.card;

import com.smartcredit.card.dto.GenerateVirtualCardRequest;
import com.smartcredit.card.dto.VirtualCardMapper;
import com.smartcredit.card.dto.VirtualCardResponse;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.repository.VirtualCardRepository;
import com.smartcredit.card.service.CardNumberGenerator;
import com.smartcredit.card.service.VirtualCardGenerationService;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VirtualCardGenerationServiceTest {

    @Mock
    private VirtualCardRepository virtualCardRepository;

    private PasswordEncoder passwordEncoder;
    private VirtualCardGenerationService service;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        VirtualCardMapper mapper = new VirtualCardMapper(passwordEncoder);
        service = new VirtualCardGenerationService(
                virtualCardRepository,
                new CardNumberGenerator(),
                passwordEncoder,
                mapper,
                4
        );
    }

    @Test
    void generateVirtualCard_newApplication_savesHashedPanAndReturnsMaskedInactiveCard() {
        GenerateVirtualCardRequest request = sampleRequest("APP-9001");
        when(virtualCardRepository.findByApplicationId("APP-9001")).thenReturn(Optional.empty());
        when(virtualCardRepository.save(any(VirtualCard.class))).thenAnswer(inv -> {
            VirtualCard card = inv.getArgument(0);
            card.setId(UUID.randomUUID());
            card.setCreatedAt(Instant.now());
            return card;
        });

        VirtualCardResponse response = service.generateVirtualCard(request);

        assertNotNull(response.getId());
        assertEquals("APP-9001", response.getApplicationId());
        assertEquals("CUST-501", response.getCustomerId());
        assertEquals("PRIYA SHARMA", response.getCardHolderName());
        assertEquals(CardStatus.INACTIVE, response.getCardStatus());
        assertEquals(new BigDecimal("200000.00"), response.getCreditLimit());
        assertTrue(response.getMaskedCardNumber().startsWith("XXXX-XXXX-XXXX-"));

        ArgumentCaptor<VirtualCard> captor = ArgumentCaptor.forClass(VirtualCard.class);
        verify(virtualCardRepository).save(captor.capture());
        VirtualCard saved = captor.getValue();
        assertTrue(saved.getCardNumber().startsWith("$2"));
        assertEquals(CardStatus.INACTIVE, saved.getCardStatus());
        assertFalse(saved.toString().contains("400000"));
    }

    @Test
    void generateVirtualCard_existingApplication_returnsCachedCardIdempotently() {
        VirtualCard existing = new VirtualCard();
        existing.setId(UUID.randomUUID());
        existing.setApplicationId("APP-9001");
        existing.setCustomerId("CUST-501");
        existing.setMaskedCardNumber("XXXX-XXXX-XXXX-4242");
        existing.setCardHolderName("PRIYA SHARMA");
        existing.setExpiryDate(LocalDate.now().plusYears(4));
        existing.setCreditLimit(new BigDecimal("200000.00"));
        existing.setCardStatus(CardStatus.INACTIVE);
        existing.setCreatedAt(Instant.now());

        when(virtualCardRepository.findByApplicationId("APP-9001")).thenReturn(Optional.of(existing));

        VirtualCardResponse response = service.generateVirtualCard(sampleRequest("APP-9001"));

        assertEquals(existing.getId(), response.getId());
        assertEquals("XXXX-XXXX-XXXX-4242", response.getMaskedCardNumber());
        verify(virtualCardRepository, never()).save(any());
    }

    @Test
    void getByCustomerId_returnsMappedResponses() {
        VirtualCard card = new VirtualCard();
        card.setId(UUID.randomUUID());
        card.setCustomerId("CUST-501");
        card.setApplicationId("APP-1");
        card.setMaskedCardNumber("XXXX-XXXX-XXXX-1111");
        when(virtualCardRepository.findByCustomerIdOrderByCreatedAtDesc("CUST-501"))
                .thenReturn(List.of(card));

        List<VirtualCardResponse> results = service.getByCustomerId("CUST-501");

        assertEquals(1, results.size());
        assertEquals("XXXX-XXXX-XXXX-1111", results.get(0).getMaskedCardNumber());
    }

    private GenerateVirtualCardRequest sampleRequest(String applicationId) {
        GenerateVirtualCardRequest request = new GenerateVirtualCardRequest();
        request.setCustomerId("CUST-501");
        request.setApplicationId(applicationId);
        request.setCardHolderName("Priya Sharma");
        request.setCreditLimit(new BigDecimal("200000"));
        return request;
    }
}
