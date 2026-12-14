package com.portfolio.contracts.contract.application;

import com.portfolio.contracts.audit.application.AuditService;
import com.portfolio.contracts.contract.application.dto.*;
import com.portfolio.contracts.contract.domain.Contract;
import com.portfolio.contracts.contract.domain.ContractStatus;
import com.portfolio.contracts.contract.infrastructure.ContractRepository;
import com.portfolio.contracts.customer.application.CustomerService;
import com.portfolio.contracts.customer.domain.Customer;
import com.portfolio.contracts.customer.domain.CustomerStatus;
import com.portfolio.contracts.installment.application.dto.InstallmentResponse;
import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import com.portfolio.contracts.installment.infrastructure.InstallmentRepository;
import com.portfolio.contracts.payment.infrastructure.PaymentRepository;
import com.portfolio.contracts.renegotiation.application.dto.RenegotiationResponse;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ContractService {

    private final ContractRepository contractRepository;
    private final InstallmentRepository installmentRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerService customerService;
    private final AuditService auditService;
    private final RenegotiationRepository renegotiationRepository;

    public ContractService(ContractRepository contractRepository,
                           InstallmentRepository installmentRepository,
                           PaymentRepository paymentRepository,
                           CustomerService customerService,
                           AuditService auditService,
                           RenegotiationRepository renegotiationRepository) {
        this.contractRepository = contractRepository;
        this.installmentRepository = installmentRepository;
        this.paymentRepository = paymentRepository;
        this.customerService = customerService;
        this.auditService = auditService;
        this.renegotiationRepository = renegotiationRepository;
    }

    @Transactional
    public ContractResponse create(ContractCreateRequest request) {
        Customer customer = customerService.findEntity(request.getCustomerId());
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.CUSTOMER_INACTIVE, HttpStatus.CONFLICT, "Customer is inactive and cannot create contracts.");
        }
        if (request.getInterestRate() != null && request.getInterestRate().compareTo(BigDecimal.ZERO) != 0) {
            // v1: no interest calculation; accept 0.0 only to keep behavior explicit
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Only interestRate 0.0 is supported in v1.");
        }
        Contract contract = new Contract();
        contract.setCustomerId(customer.getId());
        contract.setContractNumber(generateContractNumber());
        contract.setPrincipalAmount(scale(request.getPrincipalAmount()));
        contract.setInterestRate(scaleRate(request.getInterestRate()));
        contract.setInstallmentCount(request.getInstallmentCount());
        contract.setStatus(ContractStatus.ACTIVE);
        Contract saved = contractRepository.save(contract);

        List<BigDecimal> amounts = splitAmount(saved.getPrincipalAmount(), saved.getInstallmentCount());
        List<Installment> installments = new ArrayList<Installment>();
        for (int i = 0; i < amounts.size(); i++) {
            Installment inst = new Installment();
            inst.setContractId(saved.getId());
            inst.setInstallmentNumber(i + 1);
            inst.setAmount(amounts.get(i));
            inst.setDueDate(request.getFirstDueDate().plusMonths(i));
            inst.setStatus(InstallmentStatus.PENDING);
            installments.add(inst);
        }
        installmentRepository.saveAll(installments);
        auditService.record("CONTRACT", saved.getId(), "CONTRACT_CREATED", null);
        return ContractResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ContractResponse get(UUID id) {
        return ContractResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<ContractResponse> list(UUID customerId, ContractStatus status, String contractNumber,
                                       OffsetDateTime createdFrom, OffsetDateTime createdTo, Pageable pageable) {
        return contractRepository.search(customerId, status, contractNumber, createdFrom, createdTo, pageable)
                .map(ContractResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ContractResponse> listByCustomer(UUID customerId, Pageable pageable) {
        customerService.findEntity(customerId);
        return contractRepository.findByCustomerId(customerId, pageable).map(ContractResponse::from);
    }

    @Transactional(readOnly = true)
    public List<InstallmentResponse> listInstallments(UUID contractId) {
        findEntity(contractId);
        List<Installment> items = installmentRepository.findByContractIdOrderByInstallmentNumberAsc(contractId);
        List<InstallmentResponse> responses = new ArrayList<InstallmentResponse>();
        for (Installment i : items) {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            responses.add(InstallmentResponse.from(applyOverdueView(i, paid), paid));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public ContractBalanceResponse getBalance(UUID contractId) {
        Contract contract = findEntity(contractId);
        List<Installment> installments = installmentRepository.findByContractIdOrderByInstallmentNumberAsc(contractId);
        BigDecimal totalPaid = BigDecimal.ZERO;
        long paidCount = 0;
        long openCount = 0;
        for (Installment i : installments) {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            totalPaid = totalPaid.add(paid);
            BigDecimal outstanding = i.getAmount().subtract(paid);
            if (outstanding.compareTo(BigDecimal.ZERO) <= 0) paidCount++; else openCount++;
        }
        BigDecimal outstandingBalance = contract.getPrincipalAmount().subtract(totalPaid);
        if (outstandingBalance.compareTo(BigDecimal.ZERO) < 0) outstandingBalance = BigDecimal.ZERO;
        return new ContractBalanceResponse(contract.getId(), contract.getPrincipalAmount(), scale(totalPaid), scale(outstandingBalance), paidCount, openCount);
    }

    @Transactional(readOnly = true)
    public Contract findEntity(UUID id) {
        return contractRepository.findById(id).orElseThrow(() -> new NotFoundException(ErrorCode.CONTRACT_NOT_FOUND, "Contract not found."));
    }

    @Transactional(readOnly = true)
    public ContractHistoryResponse getHistory(UUID id) {
        ContractResponse contract = get(id);
        ContractBalanceResponse balance = getBalance(id);
        List<InstallmentResponse> installments = listInstallments(id);
        RenegotiationResponse asOriginal = renegotiationRepository.findByOriginalContractId(id).map(RenegotiationResponse::from).orElse(null);
        RenegotiationResponse asNew = renegotiationRepository.findByNewContractId(id).map(RenegotiationResponse::from).orElse(null);
        return new ContractHistoryResponse(contract, balance, installments, asOriginal, asNew);
    }

    @Transactional
    public ContractResponse cancel(UUID id) {
        Contract contract = contractRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.CONTRACT_NOT_FOUND, "Contract not found."));
        if (contract.getStatus() == ContractStatus.CANCELLED) {
            throw new BusinessException(ErrorCode.CONTRACT_ALREADY_CANCELLED, HttpStatus.CONFLICT, "Contract is already cancelled.");
        }
        if (contract.getStatus() == ContractStatus.PAID || contract.getStatus() == ContractStatus.RENEGOTIATED) {
            throw new BusinessException(ErrorCode.CONTRACT_NOT_PAYABLE, HttpStatus.CONFLICT, "Contract cannot be cancelled in its current status.");
        }
        List<Installment> installments = installmentRepository.findByContractIdOrderByInstallmentNumberAsc(id);
        for (Installment i : installments) {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            if (paid.compareTo(BigDecimal.ZERO) > 0) {
                throw new BusinessException(ErrorCode.CONTRACT_NOT_PAYABLE, HttpStatus.CONFLICT, "Contract with confirmed payments cannot be cancelled.");
            }
        }
        contract.setStatus(ContractStatus.CANCELLED);
        for (Installment i : installments) {
            if (i.getStatus() != InstallmentStatus.PAID && i.getStatus() != InstallmentStatus.RENEGOTIATED) {
                i.setStatus(InstallmentStatus.CANCELLED);
            }
        }
        installmentRepository.saveAll(installments);
        Contract saved = contractRepository.save(contract);
        auditService.record("CONTRACT", saved.getId(), "CONTRACT_CANCELLED", null);
        return ContractResponse.from(saved);
    }

    @Transactional
    public void recalculateContractStatus(UUID contractId) {
        Contract contract = contractRepository.findByIdForUpdate(contractId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.CONTRACT_NOT_FOUND, "Contract not found."));
        if (contract.getStatus() == ContractStatus.RENEGOTIATED || contract.getStatus() == ContractStatus.CANCELLED) {
            return;
        }
        List<Installment> installments = installmentRepository.findByContractIdOrderByInstallmentNumberAsc(contractId);
        boolean allPaid = !installments.isEmpty();
        boolean hasOverdue = false;
        for (Installment i : installments) {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            BigDecimal outstanding = i.getAmount().subtract(paid);
            if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
                // paid
            } else {
                allPaid = false;
                if (i.getDueDate().isBefore(LocalDate.now())) {
                    hasOverdue = true;
                }
            }
        }
        if (allPaid) {
            contract.setStatus(ContractStatus.PAID);
        } else if (hasOverdue) {
            contract.setStatus(ContractStatus.OVERDUE);
        } else {
            contract.setStatus(ContractStatus.ACTIVE);
        }
        contractRepository.save(contract);
    }

    public static List<BigDecimal> splitAmount(BigDecimal total, int count) {
        BigDecimal totalScaled = total.setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal base = totalScaled.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
        BigDecimal remainder = totalScaled.subtract(base.multiply(BigDecimal.valueOf(count)));
        int extraCents = remainder.movePointRight(2).intValueExact();
        List<BigDecimal> result = new ArrayList<BigDecimal>(count);
        for (int i = 0; i < count; i++) {
            BigDecimal amount = base;
            if (i < extraCents) {
                amount = amount.add(new BigDecimal("0.01"));
            }
            result.add(amount.setScale(2, RoundingMode.UNNECESSARY));
        }
        return result;
    }

    private String generateContractNumber() {
        // Deterministic enough for uniqueness in practice; DB unique constraint is the real guard.
        String base = "CT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        while (contractRepository.existsByContractNumber(base)) {
            base = "CT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        }
        return base;
    }

    private Installment applyOverdueView(Installment i, BigDecimal paid) {
        BigDecimal outstanding = i.getAmount().subtract(paid == null ? BigDecimal.ZERO : paid);
        if (outstanding.compareTo(BigDecimal.ZERO) > 0 && i.getDueDate().isBefore(LocalDate.now())
                && (i.getStatus() == InstallmentStatus.PENDING || i.getStatus() == InstallmentStatus.PARTIALLY_PAID || i.getStatus() == InstallmentStatus.OVERDUE)) {
            i.setStatus(InstallmentStatus.OVERDUE);
        }
        return i;
    }

    private BigDecimal scale(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
    private BigDecimal scaleRate(BigDecimal v) { return v == null ? new BigDecimal("0.000000") : v.setScale(6, RoundingMode.HALF_UP); }
}
