package com.smartcredit.creditrating.repository;

import com.smartcredit.creditrating.entity.ProcessedApplicationEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProcessedApplicationEventRepository extends JpaRepository<ProcessedApplicationEvent, Long> {

    Optional<ProcessedApplicationEvent> findByApplicationId(String applicationId);

    boolean existsByApplicationId(String applicationId);
}
