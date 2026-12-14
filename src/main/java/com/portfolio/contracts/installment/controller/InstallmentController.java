package com.portfolio.contracts.installment.controller;

import com.portfolio.contracts.installment.application.InstallmentService;
import com.portfolio.contracts.installment.application.dto.InstallmentResponse;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import com.portfolio.contracts.payment.application.dto.PaymentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/installments")
@Validated
public class InstallmentController {

    private final InstallmentService installmentService;

    public InstallmentController(InstallmentService installmentService) {
        this.installmentService = installmentService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<InstallmentResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(installmentService.get(id));
    }

    @GetMapping
    public ResponseEntity<Page<InstallmentResponse>> list(@RequestParam(required = false) UUID contractId,
                                                          @RequestParam(required = false) UUID customerId,
                                                          @RequestParam(required = false) InstallmentStatus status,
                                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDateFrom,
                                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDateTo,
                                                          @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(installmentService.list(contractId, customerId, status, dueDateFrom, dueDateTo, pageable));
    }

    @GetMapping("/overdue")
    public ResponseEntity<Page<InstallmentResponse>> overdue(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(installmentService.listOverdue(pageable));
    }

    @GetMapping("/due")
    public ResponseEntity<Page<InstallmentResponse>> due(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                         @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(installmentService.list(null, null, null, date, date, pageable));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<Page<PaymentResponse>> payments(@PathVariable UUID id, @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(installmentService.listPayments(id, pageable));
    }
}
