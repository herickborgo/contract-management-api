package com.portfolio.contracts.renegotiation.application;

import com.portfolio.contracts.audit.application.AuditService;
import com.portfolio.contracts.contract.domain.Contract;
import com.portfolio.contracts.contract.domain.ContractStatus;
import com.portfolio.contracts.contract.infrastructure.ContractRepository;
import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import com.portfolio.contracts.installment.infrastructure.InstallmentRepository;
import com.portfolio.contracts.payment.infrastructure.PaymentRepository;
import com.portfolio.contracts.renegotiation.application.dto.RenegotiationCreateRequest;
import com.portfolio.contracts.renegotiation.application.dto.RenegotiationResponse;
import com.portfolio.contracts.renegotiation.domain.Renegotiation;
import com.portfolio.contracts.renegotiation.infrastructure.RenegotiationRepository;
import com.portfolio.contracts.shared.exception.BusinessException;
import com.portfolio.contracts.shared.exception.ErrorCode;
import com.portfolio.contracts.shared.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class RenegotiationService {

    private final RenegotiationRepository renegotiationRepository;
    private final ContractRepository contractRepository;
    private final InstallmentRepository installmentRepository;
    private final PaymentRepository paymentRepository;
    private final AuditService auditService;

    public RenegotiationService(RenegotiationRepository renegotiationRepository,
                                ContractRepository contractRepository,
                                InstallmentRepository installmentRepository,
                                PaymentRepository paymentRepository,
                                AuditService auditService) {
        this.renegotiationRepository = renegotiationRepository;
        this.contractRepository = contractRepository;
        this.installmentRepository = installmentRepository;
        this.paymentRepository = paymentRepository;
        this.auditService = auditService;
    }

    @Transactional
    public RenegotiationResponse renotiate(UUID originalContractId, RenegotiationCreateRequest request) { return renegotiate(originalContractId, request); }

    public RenegotiationResponse renegotiate(UUID originalContractId, RenegotiationCreateRequest request) {
        if (request.getInterestRate() != null && request.getInterestRate().compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Only interestRate 0.0 is supported in v1.");
        }
        Contract original = contractRepository.findByIdForUpdate(originalContractId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.CONTRACT_NOT_FOUND, "Contract not found."));
        if (original.getStatus() == ContractStatus.RENEGOTIATED || original.getStatus() == ContractStatus.CANCELLED || original.getStatus() == ContractStatus.PAID) {
            throw new BusinessException(ErrorCode.CONTRACT_NOT_RENEGOTIABLE, HttpStatus.CONFLICT, "Contract cannot be renegotiated in its current status.");
        }

        List<Installment> installments = installmentRepository.findByContractIdOrderByInstallmentNumberAsc(original.getId());
        BigDecimal outstanding = BigDecimal.ZERO;
        for (Installment i : installments) {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            BigDecimal remaining = i.getAmount().subtract(paid == null ? BigDecimal.ZERO : paid);
            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                outstanding = outstanding.add(remaining);
            }
        }
        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.CONTRACT_NOT_RENEGOTIABLE, HttpStatus.CONFLICT, "Contract has no outstanding balance to renegotiate.");
        }

        Contract newContract = new Contract();
        newContract.setCustomerId(original.getCustomerId());
        newContract.setParentContractId(original.getId());
        newContract.setContractNumber(generateContractNumber());
        newContract.setPrincipalAmount(outstanding.setScale(2));
        newContract.setInterestRate(request.getInterestRate().setScale(6));
        newContract.setInstallmentCount(request.getInstallmentCount());
        newContract.setStatus(ContractStatus.ACTIVE);
        Contract savedNew = contractRepository.save(newContract);

        List<BigDecimal> amounts = splitAmount(savedNew.getPrincipalAmount(), savedNew.getInstallmentCount());
        List<Installment> newInstallments = new ArrayList<Installment>();
        for (int idx = 0; idx < amounts.size(); idx++) {
            Installment inst = new Installment();
            inst.setContractId(savedNew.getId());
            inst.setInstallmentNumber(idx + 1);
            inst.setAmount(amounts.get(idx));
            inst.setDueDate(request.getFirstDueDate().plusMonths(idx));
            inst.setStatus(InstallmentStatus.PENDING);
            newInstallments.add(inst);
        }
        installmentRepository.saveAll(newInstallments);

        for (Installment i : installments) {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            BigDecimal remaining = i.getAmount().subtract(paid == null ? BigDecimal.ZERO : paid);
            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                i.setStatus(InstallmentStatus.RENEGOTIATED);
            }
        }
        installmentRepository.saveAll(installments);
        original.setStatus(ContractStatus.RENEGOTIATED);
        contractRepository.save(original);

        Renegotiation renegotiation = new Renegotiation();
        renegotiation.setOriginalContractId(original.getId());
        renegotiation.setNewContractId(savedNew.getId());
        renegotiation.setOriginalBalance(outstanding.setScale(2));
        renegotiation.setNewContractAmount(savedNew.getPrincipalAmount());
        Renegotiation saved = renegotiationRepository.save(renegotiation);

        auditService.record("CONTRACT", original.getId(), "CONTRACT_RENEGOTIATED", null);
        auditService.record("CONTRACT", savedNew.getId(), "CONTRACT_CREATED", null);
        return RenegotiationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public RenegotiationResponse get(UUID id) {
        Renegotiation r = renegotiationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.CONTRACT_NOT_FOUND, "Renegotiation not found."));
        return RenegotiationResponse.from(r);
    }

    @Transactional(readOnly = true)
    public Page<RenegotiationResponse> list(Pageable pageable) {
        return renegotiationRepository.findAll(pageable).map(RenegotiationResponse::from);
    }

    private String generateContractNumber() {
        String base = "CT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        while (contractRepository.existsByContractNumber(base)) {
            base = "CT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        }
        return base;
    }

    private static List<BigDecimal> splitAmount(BigDecimal total, int count) {
        BigDecimal totalScaled = total.setScale(2, java.math.RoundingMode.UNNECESSARY);
        BigDecimal base = totalScaled.divide(BigDecimal.valueOf(count), 2, java.math.RoundingMode.DOWN);
        BigDecimal remainder = totalScaled.subtract(base.multiply(BigDecimal.valueOf(count)));
        int extraCents = remainder.movePointRight(2).intValueExact();
        List<BigDecimal> result = new ArrayList<BigDecimal>(count);
        for (int i = 0; i < count; i++) {
            BigDecimal amount = base;
            if (i < extraCents) amount = amount.add(new BigDecimal("0.01"));
            result.add(amount.setScale(2, java.math.RoundingMode.UNNECESSARY));
        }
        return result;
    }
}
