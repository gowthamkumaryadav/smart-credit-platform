package com.smartcredit.card.repository;

import com.smartcredit.card.entity.CardSecurityAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CardSecurityAuditRepository extends JpaRepository<CardSecurityAudit, UUID> {

    List<CardSecurityAudit> findByApplicationIdOrderByCreatedAtDesc(String applicationId);

    List<CardSecurityAudit> findByCardIdOrderByCreatedAtDesc(UUID cardId);
}
