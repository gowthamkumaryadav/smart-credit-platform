package com.smartcredit.card.repository;

import com.smartcredit.card.entity.VirtualCard;
import com.smartcredit.card.model.CardStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VirtualCardRepository extends JpaRepository<VirtualCard, UUID> {

    Optional<VirtualCard> findByApplicationId(String applicationId);

    boolean existsByApplicationId(String applicationId);

    List<VirtualCard> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    List<VirtualCard> findByCardStatusOrderByCreatedAtDesc(CardStatus cardStatus);

    List<VirtualCard> findByCustomerIdAndCardStatusOrderByCreatedAtDesc(String customerId, CardStatus cardStatus);
}
