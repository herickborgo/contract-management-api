package com.portfolio.contracts.customer.infrastructure;

import com.portfolio.contracts.customer.domain.Customer;
import com.portfolio.contracts.customer.domain.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    boolean existsByDocument(String document);
    Optional<Customer> findByDocument(String document);
    Page<Customer> findByStatus(CustomerStatus status, Pageable pageable);
}
