package com.portfolio.contracts.customer.controller;

import com.portfolio.contracts.contract.application.ContractService;
import com.portfolio.contracts.contract.application.dto.ContractResponse;
import com.portfolio.contracts.customer.application.CustomerService;
import com.portfolio.contracts.customer.application.dto.*;
import com.portfolio.contracts.customer.domain.CustomerStatus;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
@Validated
public class CustomerController {

    private final CustomerService customerService;
    private final ContractService contractService;

    public CustomerController(CustomerService customerService, @Lazy ContractService contractService) {
        this.customerService = customerService;
        this.contractService = contractService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(customerService.get(id));
    }

    @GetMapping
    public ResponseEntity<Page<CustomerResponse>> list(@RequestParam(required = false) CustomerStatus status,
                                                       @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(customerService.list(status, pageable));
    }

    @GetMapping("/{id}/contracts")
    public ResponseEntity<Page<ContractResponse>> listContracts(@PathVariable UUID id,
                                                                @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(contractService.listByCustomer(id, pageable));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CustomerResponse> update(@PathVariable UUID id, @Valid @RequestBody CustomerUpdateRequest request) {
        return ResponseEntity.ok(customerService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<CustomerResponse> updateStatus(@PathVariable UUID id, @Valid @RequestBody CustomerStatusUpdateRequest request) {
        return ResponseEntity.ok(customerService.updateStatus(id, request));
    }
}
