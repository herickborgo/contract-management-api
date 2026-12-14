package com.portfolio.contracts.payment.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.contracts.audit.application.AuditService;
import com.portfolio.contracts.contract.application.ContractService;
import com.portfolio.contracts.installment.application.InstallmentService;
import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import com.portfolio.contracts.installment.infrastructure.InstallmentRepository;
import com.portfolio.contracts.payment.application.dto.PaymentCreateRequest;
import com.portfolio.contracts.payment.application.dto.PaymentResponse;
import com.portfolio.contracts.payment.domain.IdempotencyRecord;
import com.portfolio.contracts.payment.domain.Payment;
import com.portfolio.contracts.payment.domain.PaymentStatus;
import com.portfolio.contracts.payment.infrastructure.IdempotencyRecordRepository;
import com.portfolio.contracts.payment.infrastructure.PaymentRepository;
import com.portfolio.contracts.shared.exception.BusinessException;
import com.portfolio.contracts.shared.exception.ConflictException;
import com.portfolio.contracts.shared.exception.ErrorCode;
import com.portfolio.contracts.shared.exception.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;

import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private static final String PAYMENT_OPERATION = "PAYMENT_CREATE";

    private final PaymentRepository paymentRepository;
    private final InstallmentRepository installmentRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final InstallmentService installmentService;
    private final ContractService contractService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public PaymentService(PaymentRepository paymentRepository,
                          InstallmentRepository installmentRepository,
                          IdempotencyRecordRepository idempotencyRecordRepository,
                          InstallmentService installmentService,
                          ContractService contractService,
                          AuditService auditService,
                          ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.installmentRepository = installmentRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.installmentService = installmentService;
        this.contractService = contractService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PaymentResponse register(PaymentCreateRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_REQUIRED, HttpStatus.BAD_REQUEST, "Idempotency-Key header is required.");
        }
        String hash = hashRequest(request);
        IdempotencyRecord record = acquireIdempotencyRecord(idempotencyKey, hash);
        if (record.getStatus().equals("COMPLETED")) {
            return readStoredResponse(record);
        }

        Installment installment = installmentRepository.findByIdForUpdate(request.getInstallmentId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.INSTALLMENT_NOT_FOUND, "Installment not found."));
        if (installment.getStatus() == InstallmentStatus.PAID || installment.getStatus() == InstallmentStatus.RENEGOTIATED || installment.getStatus() == InstallmentStatus.CANCELLED) {
            throw new BusinessException(ErrorCode.INSTALLMENT_NOT_PAYABLE, HttpStatus.CONFLICT, "Installment is not payable.");
        }
        BigDecimal confirmed = paymentRepository.sumConfirmedByInstallmentId(installment.getId());
        BigDecimal outstanding = installment.getAmount().subtract(confirmed);
        if (request.getAmount().compareTo(outstanding) > 0) {
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_EXCEEDS_BALANCE, HttpStatus.CONFLICT, "Payment amount exceeds installment outstanding balance.");
        }

        Payment payment = new Payment();
        payment.setInstallmentId(installment.getId());
        payment.setAmount(request.getAmount().setScale(2));
        payment.setPaymentDate(request.getPaymentDate());
        payment.setExternalReference(request.getExternalReference());
        payment.setStatus(PaymentStatus.CONFIRMED);
        Payment saved = paymentRepository.save(payment);

        installmentService.refreshInstallmentStatus(installment);
        contractService.recalculateContractStatus(installment.getContractId());
        auditService.record("PAYMENT", saved.getId(), "PAYMENT_CONFIRMED", null);

        PaymentResponse response = PaymentResponse.from(saved);
        record.setStatus("COMPLETED");
        record.setResponseStatus(201);
        record.setResponseBody(writeJson(response));
        record.setCompletedAt(OffsetDateTime.now());
        idempotencyRecordRepository.save(record);
        return response;
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(UUID id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found."));
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> list(Pageable pageable) {
        return paymentRepository.findAll(pageable).map(PaymentResponse::from);
    }

    @Transactional
    public PaymentResponse reverse(UUID id, String reason) {
        Payment payment = paymentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found."));
        if (payment.getStatus() == PaymentStatus.REVERSED) {
            throw new BusinessException(ErrorCode.PAYMENT_ALREADY_REVERSED, HttpStatus.CONFLICT, "Payment is already reversed.");
        }
        Installment installment = installmentRepository.findByIdForUpdate(payment.getInstallmentId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.INSTALLMENT_NOT_FOUND, "Installment not found."));

        payment.setStatus(PaymentStatus.REVERSED);
        Payment saved = paymentRepository.save(payment);
        installmentService.refreshInstallmentStatus(installment);
        contractService.recalculateContractStatus(installment.getContractId());
        auditService.record("PAYMENT", saved.getId(), "PAYMENT_REVERSED", reason == null ? null : java.util.Collections.singletonMap("reason", reason));
        return PaymentResponse.from(saved);
    }

    private IdempotencyRecord acquireIdempotencyRecord(String key, String hash) {
        Optional<IdempotencyRecord> existing = idempotencyRecordRepository.findForUpdate(key, PAYMENT_OPERATION);
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();
            if (!record.getRequestHash().equals(hash)) {
                throw new ConflictException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT, "Idempotency-Key was already used with a different request payload.");
            }
            if ("IN_PROGRESS".equals(record.getStatus())) {
                throw new ConflictException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT, "A request with this Idempotency-Key is already in progress.");
            }
            return record;
        }
        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(key);
        record.setOperation(PAYMENT_OPERATION);
        record.setRequestHash(hash);
        record.setStatus("IN_PROGRESS");
        try {
            return idempotencyRecordRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException e) {
            IdempotencyRecord concurrent = idempotencyRecordRepository.findForUpdate(key, PAYMENT_OPERATION)
                    .orElseThrow(() -> e);
            if (!concurrent.getRequestHash().equals(hash)) {
                throw new ConflictException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT, "Idempotency-Key was already used with a different request payload.");
            }
            if (!"COMPLETED".equals(concurrent.getStatus())) {
                throw new ConflictException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT, "A request with this Idempotency-Key is already in progress.");
            }
            return concurrent;
        }
    }

    private PaymentResponse readStoredResponse(IdempotencyRecord record) {
        try {
            return objectMapper.readValue(record.getResponseBody(), PaymentResponse.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read stored idempotent response.");
        }
    }

    private String hashRequest(PaymentCreateRequest request) {
        try {
            String canonical = objectMapper.writeValueAsString(request);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (JsonProcessingException | NoSuchAlgorithmException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to hash request.");
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize response.");
        }
    }
}
