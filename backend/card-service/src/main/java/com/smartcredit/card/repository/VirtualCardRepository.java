package com.smartcredit.card.repository;

import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.model.CardStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VirtualCardRepository extends JpaRepository<VirtualCard, UUID> {

    Optional<VirtualCard> findByApplicationId(String applicationId);

    boolean existsByApplicationId(String applicationId);

    List<VirtualCard> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    List<VirtualCard> findByCardStatusOrderByCreatedAtDesc(CardStatus cardStatus);

    List<VirtualCard> findByCustomerIdAndCardStatusOrderByCreatedAtDesc(String customerId, CardStatus cardStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE VirtualCard c
            SET c.cardNumber = :cardNumberHash,
                c.maskedCardNumber = :maskedCardNumber,
                c.initialPinHash = :initialPinHash,
                c.credentialsClaimed = true,
                c.credentialsClaimedAt = :claimedAt
            WHERE c.id = :cardId
              AND c.credentialsClaimed = false
              AND c.pinChanged = false
            """)
    int claimCredentialsAtomically(
            @Param("cardId") UUID cardId,
            @Param("cardNumberHash") String cardNumberHash,
            @Param("maskedCardNumber") String maskedCardNumber,
            @Param("initialPinHash") String initialPinHash,
            @Param("claimedAt") Instant claimedAt
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE VirtualCard c
            SET c.pinHash = :newPinHash,
                c.initialPinHash = null,
                c.pinChanged = true,
                c.pinChangedAt = :changedAt
            WHERE c.id = :cardId
              AND c.credentialsClaimed = true
              AND c.pinChanged = false
              AND c.initialPinHash IS NOT NULL
            """)
    int changeInitialPinAtomically(
            @Param("cardId") UUID cardId,
            @Param("newPinHash") String newPinHash,
            @Param("changedAt") Instant changedAt
    );
}
