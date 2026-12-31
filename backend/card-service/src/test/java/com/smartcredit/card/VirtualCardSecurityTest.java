package com.smartcredit.card;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.smartcredit.card.config.CryptoConfig;
import com.smartcredit.card.controller.VirtualCardActivationController;
import com.smartcredit.card.controller.VirtualCardPinController;
import com.smartcredit.card.dto.ActivateCardRequest;
import com.smartcredit.card.dto.CardActivationResponse;
import com.smartcredit.card.dto.CreateVirtualCardRequest;
import com.smartcredit.card.dto.ErrorResponse;
import com.smartcredit.card.dto.GenerateVirtualCardRequest;
import com.smartcredit.card.dto.PinSetupResponse;
import com.smartcredit.card.dto.SetupPinRequest;
import com.smartcredit.card.dto.VirtualCardMapper;
import com.smartcredit.card.dto.VirtualCardResponse;
import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.exception.CardNotFoundException;
import com.smartcredit.card.exception.GlobalExceptionHandler;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.exception.InvalidPinException;
import com.smartcredit.card.exception.UnauthorizedCardAccessException;
import com.smartcredit.card.model.CardStatus;
import com.smartcredit.card.repository.VirtualCardRepository;
import com.smartcredit.card.service.CardNumberGenerator;
import com.smartcredit.card.service.VirtualCardActivationService;
import com.smartcredit.card.service.VirtualCardGenerationService;
import com.smartcredit.card.service.VirtualCardPinService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VirtualCardSecurityTest {

    @Mock
    private VirtualCardRepository repository;

    private PasswordEncoder passwordEncoder;
    private VirtualCardMapper mapper;
    private VirtualCardGenerationService generationService;
    private VirtualCardPinService pinService;
    private VirtualCardActivationService activationService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        mapper = new VirtualCardMapper(passwordEncoder);
        generationService = new VirtualCardGenerationService(
                repository, new CardNumberGenerator(), passwordEncoder, mapper, 4);
        pinService = new VirtualCardPinService(repository, passwordEncoder);
        activationService = new VirtualCardActivationService(repository, passwordEncoder);

        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    void fullLifecycle_enforcesOwnershipHashingStatusTransitionsAndSafeResponses() throws Exception {
        Map<UUID, VirtualCard> store = new HashMap<>();
        when(repository.findByApplicationId(any())).thenAnswer(inv -> {
            String appId = inv.getArgument(0);
            return store.values().stream().filter(c -> appId.equals(c.getApplicationId())).findFirst();
        });
        when(repository.findById(any())).thenAnswer(inv -> Optional.ofNullable(store.get(inv.getArgument(0))));
        when(repository.save(any(VirtualCard.class))).thenAnswer(inv -> {
            VirtualCard card = inv.getArgument(0);
            if (card.getId() == null) {
                card.setId(UUID.randomUUID());
            }
            if (card.getCreatedAt() == null) {
                card.setCreatedAt(Instant.now());
            }
            store.put(card.getId(), card);
            return card;
        });

        // 1. Generate virtual card (INACTIVE, pinSet=false, masked PAN only)
        GenerateVirtualCardRequest genReq = new GenerateVirtualCardRequest();
        genReq.setCustomerId("CUST-SEC-1");
        genReq.setApplicationId("APP-SEC-1");
        genReq.setCardHolderName("Ananya Rao");
        genReq.setCreditLimit(new BigDecimal("250000"));
        VirtualCardResponse generated = generationService.generateVirtualCard(genReq);

        assertEquals(CardStatus.INACTIVE, generated.getCardStatus());
        assertFalse(generated.isPinSet());
        assertTrue(generated.getMaskedCardNumber().matches("^XXXX-XXXX-XXXX-\\d{4}$"));

        VirtualCard storedCard = store.get(generated.getId());
        assertTrue(storedCard.getCardNumber().startsWith("$2"));

        // 2. Cannot activate before PIN setup
        assertThrows(InvalidCardOperationException.class,
                () -> activationService.activateCard(generated.getId(), "CUST-SEC-1", new ActivateCardRequest("4321")));

        // 3. Unauthorized caller cannot set PIN or activate (403)
        assertThrows(UnauthorizedCardAccessException.class,
                () -> pinService.setupPin(generated.getId(), "ATTACKER", new SetupPinRequest("4321")));
        assertThrows(UnauthorizedCardAccessException.class,
                () -> activationService.activateCard(generated.getId(), "ATTACKER", new ActivateCardRequest("4321")));

        // 4. Owner sets PIN -> BCrypt hashed, safe response
        PinSetupResponse pinResp = pinService.setupPin(generated.getId(), "CUST-SEC-1", new SetupPinRequest("4321"));
        assertTrue(pinResp.pinSet());
        assertEquals(CardStatus.INACTIVE, pinResp.cardStatus());
        assertTrue(passwordEncoder.matches("4321", storedCard.getPinHash()));
        assertNotEquals("4321", storedCard.getPinHash());

        // 5. Duplicate PIN setup rejected
        assertThrows(InvalidCardOperationException.class,
                () -> pinService.setupPin(generated.getId(), "CUST-SEC-1", new SetupPinRequest("8765")));

        // 6. Wrong PIN rejected during activation; card remains INACTIVE
        assertThrows(InvalidPinException.class,
                () -> activationService.activateCard(generated.getId(), "CUST-SEC-1", new ActivateCardRequest("9999")));
        assertEquals(CardStatus.INACTIVE, storedCard.getCardStatus());

        // 7. Correct PIN activates card
        CardActivationResponse actResp = activationService.activateCard(
                generated.getId(), "CUST-SEC-1", new ActivateCardRequest("4321"));
        assertEquals(CardStatus.ACTIVE, actResp.cardStatus());

        // 8. Duplicate activation rejected for owner; unauthorized caller still gets 403 (no status oracle)
        assertThrows(InvalidCardOperationException.class,
                () -> activationService.activateCard(generated.getId(), "CUST-SEC-1", new ActivateCardRequest("4321")));
        assertThrows(UnauthorizedCardAccessException.class,
                () -> activationService.activateCard(generated.getId(), "ATTACKER", new ActivateCardRequest("4321")));

        // 9. PIN setup rejected after activation
        assertThrows(InvalidCardOperationException.class,
                () -> pinService.setupPin(generated.getId(), "CUST-SEC-1", new SetupPinRequest("1357")));

        // 10. JSON serialization never exposes cardNumber, pinHash, raw PIN, or BCrypt hash
        String entityJson = objectMapper.writeValueAsString(storedCard);
        assertFalse(entityJson.contains("cardNumber"));
        assertFalse(entityJson.contains("pinHash"));
        assertFalse(entityJson.contains("4321"));
        assertFalse(entityJson.contains("$2"));

        String cardRespJson = objectMapper.writeValueAsString(mapper.toResponse(storedCard));
        assertFalse(cardRespJson.contains("cardNumber"));
        assertFalse(cardRespJson.contains("pinHash"));
        assertFalse(cardRespJson.contains("4321"));
        assertFalse(cardRespJson.contains("$2"));

        String pinRespJson = objectMapper.writeValueAsString(pinResp);
        assertFalse(pinRespJson.contains("pinHash"));
        assertFalse(pinRespJson.contains("4321"));
        assertFalse(pinRespJson.contains("$2"));

        String actRespJson = objectMapper.writeValueAsString(actResp);
        assertFalse(actRespJson.contains("pinHash"));
        assertFalse(actRespJson.contains("4321"));
        assertFalse(actRespJson.contains("$2"));
    }

    @Test
    void bcryptHashes_areSaltedAndDistinctForSamePin() {
        String hash1 = passwordEncoder.encode("4829");
        String hash2 = passwordEncoder.encode("4829");
        assertNotEquals(hash1, hash2);
        assertTrue(passwordEncoder.matches("4829", hash1));
        assertTrue(passwordEncoder.matches("4829", hash2));
    }

    @Test
    void cryptoConfig_rejectsWeakOrInvalidBcryptStrength() {
        CryptoConfig config = new CryptoConfig();
        ReflectionTestUtils.setField(config, "bcryptStrength", 4);
        assertThrows(IllegalStateException.class, config::passwordEncoder);

        ReflectionTestUtils.setField(config, "bcryptStrength", 32);
        assertThrows(IllegalStateException.class, config::passwordEncoder);

        ReflectionTestUtils.setField(config, "bcryptStrength", 10);
        assertTrue(config.passwordEncoder() instanceof BCryptPasswordEncoder);
    }

    @Test
    void defensiveChecks_preventNullPointerExceptions() {
        CardNumberGenerator generator = new CardNumberGenerator();
        assertThrows(IllegalArgumentException.class, () -> generator.maskCardNumber(null));
        assertThrows(IllegalArgumentException.class, () -> generator.maskCardNumber("12"));
        assertThrows(IllegalArgumentException.class, () -> mapper.maskCardNumber(null));
        assertThrows(IllegalArgumentException.class, () -> mapper.maskCardNumber("123"));

        assertThrows(IllegalArgumentException.class, () -> generationService.generateVirtualCard(null));
        GenerateVirtualCardRequest badReq = new GenerateVirtualCardRequest();
        assertThrows(IllegalArgumentException.class, () -> generationService.generateVirtualCard(badReq));

        assertThrows(IllegalArgumentException.class,
                () -> pinService.setupPin(null, "CUST-1", new SetupPinRequest("1234")));
        assertThrows(IllegalArgumentException.class,
                () -> activationService.activateCard(null, "CUST-1", new ActivateCardRequest("1234")));

        VirtualCard missingOwnerCard = new VirtualCard();
        missingOwnerCard.setId(UUID.randomUUID());
        missingOwnerCard.setCustomerId(null);
        when(repository.findById(missingOwnerCard.getId())).thenReturn(Optional.of(missingOwnerCard));
        assertThrows(UnauthorizedCardAccessException.class,
                () -> pinService.setupPin(missingOwnerCard.getId(), "CUST-1", new SetupPinRequest("1234")));
        assertThrows(UnauthorizedCardAccessException.class,
                () -> activationService.activateCard(missingOwnerCard.getId(), "CUST-1", new ActivateCardRequest("1234")));
    }

    @Test
    void globalExceptionHandler_returnsProperStatusesAndRedactsInternalErrors() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getRequestURI()).thenReturn("/api/v1/cards/test");

        assertEquals(HttpStatus.NOT_FOUND,
                handler.handleNotFound(new CardNotFoundException("Not found"), req).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN,
                handler.handleUnauthorized(new UnauthorizedCardAccessException("Forbidden"), req).getStatusCode());
        assertEquals(HttpStatus.CONFLICT,
                handler.handleInvalidOperation(new InvalidCardOperationException("Conflict"), req).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleInvalidPin(new InvalidPinException("Bad PIN"), req).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleIllegalArgument(new IllegalArgumentException("Bad arg"), req).getStatusCode());

        MissingRequestHeaderException missingAuth = mock(MissingRequestHeaderException.class);
        when(missingAuth.getHeaderName()).thenReturn("X-Customer-Id");
        assertEquals(HttpStatus.UNAUTHORIZED, handler.handleMissingHeader(missingAuth, req).getStatusCode());

        MissingRequestHeaderException missingOther = mock(MissingRequestHeaderException.class);
        when(missingOther.getHeaderName()).thenReturn("X-Trace-Id");
        assertEquals(HttpStatus.BAD_REQUEST, handler.handleMissingHeader(missingOther, req).getStatusCode());

        ResponseEntity<ErrorResponse> generic =
                handler.handleGeneric(new RuntimeException("secret SQL details"), req);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, generic.getStatusCode());
        assertFalse(generic.getBody().message().contains("secret SQL details"));
    }

    @Test
    void controllers_delegateSafelyWithoutExposingSensitiveData() {
        VirtualCard card = new VirtualCard();
        card.setId(UUID.randomUUID());
        card.setCustomerId("CUST-CTRL");
        card.setMaskedCardNumber("XXXX-XXXX-XXXX-9999");
        card.setCardStatus(CardStatus.INACTIVE);
        when(repository.findById(card.getId())).thenReturn(Optional.of(card));
        when(repository.save(any(VirtualCard.class))).thenAnswer(inv -> inv.getArgument(0));

        VirtualCardPinController pinController = new VirtualCardPinController(pinService);
        ResponseEntity<PinSetupResponse> pinResp =
                pinController.setupPin(card.getId(), "CUST-CTRL", new SetupPinRequest("2468"));
        assertEquals(HttpStatus.OK, pinResp.getStatusCode());
        assertTrue(pinResp.getBody().pinSet());

        VirtualCardActivationController actController = new VirtualCardActivationController(activationService);
        ResponseEntity<CardActivationResponse> actResp =
                actController.activateCard(card.getId(), "CUST-CTRL", new ActivateCardRequest("2468"));
        assertEquals(HttpStatus.OK, actResp.getStatusCode());
        assertEquals(CardStatus.ACTIVE, actResp.getBody().cardStatus());
    }

    @Test
    void requestToStrings_redactSensitiveCredentials() {
        CreateVirtualCardRequest createReq = new CreateVirtualCardRequest();
        createReq.setCardNumber("4000009999888877");
        createReq.setExpiryDate(LocalDate.now().plusYears(4));
        assertFalse(createReq.toString().contains("4000009999888877"));

        SetupPinRequest setupReq = new SetupPinRequest("7531");
        assertFalse(setupReq.toString().contains("7531"));

        ActivateCardRequest actReq = new ActivateCardRequest("7531");
        assertFalse(actReq.toString().contains("7531"));
    }
}
