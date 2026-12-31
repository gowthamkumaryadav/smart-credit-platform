package com.smartcredit.creditrating.repository;

import com.smartcredit.creditrating.entity.CreditScoreRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CreditScoreRepository extends JpaRepository<CreditScoreRecord, Long> {

    Optional<CreditScoreRecord> findByCustomerId(Long customerId);
}
