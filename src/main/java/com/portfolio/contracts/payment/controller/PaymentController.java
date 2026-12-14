package com.portfolio.contracts.payment.controller;

import com.portfolio.contracts.payment.application.PaymentService;
import com.portfolio.contracts.payment.application.dto.PaymentCreateRequest;
import com.portfolio.contracts.payment.application.dto.PaymentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@Validated
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                  @Valid @RequestBody PaymentCreateRequest request) {
        PaymentResponse response = paymentService.register(request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(paymentService.get(id));
    }

    @GetMapping
    public ResponseEntity<Page<PaymentResponse>> list(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(paymentService.list(pageable));
    }

    @PostMapping("/{id}/reverse")
    public ResponseEntity<PaymentResponse> reverse(@PathVariable UUID id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        return ResponseEntity.ok(paymentService.reverse(id, reason));
    }
}
