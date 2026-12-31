package com.smartcredit.card.service;

import com.smartcredit.card.entity.CardSecurityAudit;
import com.smartcredit.card.exception.InvalidCardOperationException;
import com.smartcredit.card.repository.CardSecurityAuditRepository;
import com.smartcredit.card.repository.VirtualCardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Executes short atomic database transactions for one-time credential claiming
 * and first-time PIN rotation with immutable audit logging, keeping external
 * HTTP verification outside DB transaction locks.
 */
@Service
public class CardSecurityStateService {

    public static final String ACTION_PIN_CHANGED = "PIN_CHANGED";

    private final VirtualCardRepository virtualCardRepository;
    private final CardSecurityAuditRepository auditRepository;

    public CardSecurityStateService(
            VirtualCardRepository virtualCardRepository,
            CardSecurityAuditRepository auditRepository) {
        this.virtualCardRepository = virtualCardRepository;
        this.auditRepository = auditRepository;
    }

    @Transactional
    public void claimCredentialsAtomic(
            UUID cardId,
            String cardNumberHash,
            String maskedCardNumber,
            String initialPinHash,
            Instant claimedAt) {
        int updated = virtualCardRepository.claimCredentialsAtomically(
                cardId, cardNumberHash, maskedCardNumber, initialPinHash, claimedAt
        );
        if (updated == 0) {
            throw new InvalidCardOperationException("Initial credentials have already been claimed.");
        }
    }

    @Transactional
    public void completeFirstTimePinChangeAtomic(
            UUID cardId,
            String applicationId,
            String customerId,
            String maskedCardNumber,
            String newPinHash,
            Instant changedAt) {
        int updated = virtualCardRepository.changeInitialPinAtomically(cardId, newPinHash, changedAt);
        if (updated == 0) {
            throw new InvalidCardOperationException("Initial PIN has already been changed or credentials were not claimed.");
        }

        CardSecurityAudit audit = new CardSecurityAudit(
                cardId,
                applicationId,
                customerId,
                ACTION_PIN_CHANGED,
                maskedCardNumber,
                "First-time PIN changed and initial PIN invalidated",
                changedAt
        );
        auditRepository.save(audit);
    }
}
