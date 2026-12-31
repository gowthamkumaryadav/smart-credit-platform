package com.smartcredit.application.repository;

import com.smartcredit.application.entity.CreditApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditApplicationRepository extends JpaRepository<CreditApplication, Long> {

    Optional<CreditApplication> findByApplicationId(String applicationId);

    boolean existsByApplicationId(String applicationId);

    List<CreditApplication> findByCustomerId(Long customerId);

    List<CreditApplication> findByStatus(String status);
}
