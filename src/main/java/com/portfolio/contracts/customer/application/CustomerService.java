package com.portfolio.contracts.customer.application;

import com.portfolio.contracts.audit.application.AuditService;
import com.portfolio.contracts.customer.application.dto.*;
import com.portfolio.contracts.customer.domain.Customer;
import com.portfolio.contracts.customer.domain.CustomerStatus;
import com.portfolio.contracts.customer.infrastructure.CustomerRepository;
import com.portfolio.contracts.shared.exception.ConflictException;
import com.portfolio.contracts.shared.exception.ErrorCode;
import com.portfolio.contracts.shared.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository repository;
    private final AuditService auditService;

    public CustomerService(CustomerRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional
    public CustomerResponse create(CustomerCreateRequest request) {
        if (repository.existsByDocument(request.getDocument())) {
            throw new ConflictException(ErrorCode.CUSTOMER_DOCUMENT_ALREADY_EXISTS, "A customer with this document already exists.");
        }
        Customer c = new Customer();
        c.setName(request.getName().trim());
        c.setDocument(request.getDocument());
        c.setEmail(request.getEmail().trim());
        c.setPhone(request.getPhone());
        c.setStatus(CustomerStatus.ACTIVE);
        Customer saved = repository.save(c);
        auditService.record("CUSTOMER", saved.getId(), "CUSTOMER_CREATED", null);
        return CustomerResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(UUID id) {
        return CustomerResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> list(CustomerStatus status, Pageable pageable) {
        Page<Customer> page = status == null ? repository.findAll(pageable) : repository.findByStatus(status, pageable);
        return page.map(CustomerResponse::from);
    }

    @Transactional
    public CustomerResponse update(UUID id, CustomerUpdateRequest request) {
        Customer c = findEntity(id);
        if (request.getName() != null) c.setName(request.getName().trim());
        if (request.getEmail() != null) c.setEmail(request.getEmail().trim());
        if (request.getPhone() != null) c.setPhone(request.getPhone());
        Customer saved = repository.save(c);
        auditService.record("CUSTOMER", saved.getId(), "CUSTOMER_UPDATED", null);
        return CustomerResponse.from(saved);
    }

    @Transactional
    public CustomerResponse updateStatus(UUID id, CustomerStatusUpdateRequest request) {
        Customer c = findEntity(id);
        c.setStatus(request.getStatus());
        Customer saved = repository.save(c);
        auditService.record("CUSTOMER", saved.getId(), "CUSTOMER_STATUS_CHANGED", null);
        return CustomerResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Customer findEntity(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(ErrorCode.CUSTOMER_NOT_FOUND, "Customer not found."));
    }
}
