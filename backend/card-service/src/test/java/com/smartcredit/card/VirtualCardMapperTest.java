package com.smartcredit.card;

import com.smartcredit.card.dto.CreateVirtualCardRequest;
import com.smartcredit.card.dto.VirtualCardMapper;
import com.smartcredit.card.dto.VirtualCardResponse;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.model.CardStatus;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VirtualCardMapperTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final VirtualCardMapper mapper = new VirtualCardMapper(passwordEncoder);

    @Test
    void toEntity_setsInactiveStatusHashesCardNumberAndMasks() {
        CreateVirtualCardRequest request = new CreateVirtualCardRequest();
        request.setCustomerId("CUST-101");
        request.setApplicationId("APP-202");
        request.setCardNumber("4000001234567890");
        request.setCardHolderName("Priya Sharma");
        request.setExpiryDate(LocalDate.now().plusYears(4));
        request.setCreditLimit(new BigDecimal("150000"));

        VirtualCard entity = mapper.toEntity(request);

        assertEquals(CardStatus.INACTIVE, entity.getCardStatus());
        assertEquals("XXXX-XXXX-XXXX-7890", entity.getMaskedCardNumber());
        assertEquals("PRIYA SHARMA", entity.getCardHolderName());
        assertEquals(new BigDecimal("150000.00"), entity.getCreditLimit());
        assertNotEquals("4000001234567890", entity.getCardNumber());
        assertTrue(passwordEncoder.matches("4000001234567890", entity.getCardNumber()));
        assertFalse(entity.toString().contains("4000001234567890"));
        assertFalse(request.toString().contains("4000001234567890"));
    }

    @Test
    void toResponse_exposesOnlyMaskedCardNumber() {
        VirtualCard entity = new VirtualCard();
        entity.setId(UUID.randomUUID());
        entity.setCustomerId("CUST-101");
        entity.setApplicationId("APP-202");
        entity.setCardNumber(passwordEncoder.encode("4000001234567890"));
        entity.setMaskedCardNumber("XXXX-XXXX-XXXX-7890");
        entity.setCardHolderName("PRIYA SHARMA");
        entity.setExpiryDate(LocalDate.now().plusYears(4));
        entity.setCreditLimit(new BigDecimal("150000.00"));
        entity.setCreatedAt(Instant.now());

        VirtualCardResponse response = mapper.toResponse(entity);

        assertEquals(entity.getId(), response.getId());
        assertEquals("XXXX-XXXX-XXXX-7890", response.getMaskedCardNumber());
        assertEquals(CardStatus.INACTIVE, response.getCardStatus());
        assertEquals(new BigDecimal("150000.00"), response.getCreditLimit());
    }
}
