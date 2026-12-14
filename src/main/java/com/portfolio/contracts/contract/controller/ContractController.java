package com.portfolio.contracts.contract.controller;

import com.portfolio.contracts.contract.application.ContractService;
import com.portfolio.contracts.contract.application.dto.*;
import com.portfolio.contracts.contract.domain.ContractStatus;
import com.portfolio.contracts.installment.application.dto.InstallmentResponse;
import com.portfolio.contracts.renegotiation.application.RenegotiationService;
import com.portfolio.contracts.renegotiation.application.dto.RenegotiationCreateRequest;
import com.portfolio.contracts.renegotiation.application.dto.RenegotiationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/contracts")
@Validated
public class ContractController {

    private final ContractService contractService;
    private final RenegotiationService renegotiationService;

    public ContractController(ContractService contractService, RenegotiationService renegotiationService) {
        this.contractService = contractService;
        this.renegotiationService = renegotiationService;
    }

    @PostMapping
    public ResponseEntity<ContractResponse> create(@Valid @RequestBody ContractCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contractService.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContractResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(contractService.get(id));
    }

    @GetMapping
    public ResponseEntity<Page<ContractResponse>> list(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) ContractStatus status,
            @RequestParam(required = false) String contractNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime createdTo,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(contractService.list(customerId, status, contractNumber, createdFrom, createdTo, pageable));
    }

    @GetMapping("/{id}/installments")
    public ResponseEntity<List<InstallmentResponse>> installments(@PathVariable UUID id) {
        return ResponseEntity.ok(contractService.listInstallments(id));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<ContractBalanceResponse> balance(@PathVariable UUID id) {
        return ResponseEntity.ok(contractService.getBalance(id));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ContractHistoryResponse> history(@PathVariable UUID id) {
        return ResponseEntity.ok(contractService.getHistory(id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ContractResponse> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(contractService.cancel(id));
    }

    @PostMapping("/{id}/renegotiations")
    public ResponseEntity<RenegotiationResponse> renegotiate(@PathVariable UUID id,
                                                              @Valid @RequestBody RenegotiationCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(renegotiationService.renotiate(id, request));
    }
}
