package com.smartcredit.application.repository;

import com.smartcredit.application.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Customer> findByEmailIgnoreCaseAndIdentityDocumentNumber(
            String email,
            String identityDocumentNumber
    );
}
