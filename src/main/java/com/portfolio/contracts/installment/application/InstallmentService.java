package com.portfolio.contracts.installment.application;

import com.portfolio.contracts.contract.domain.Contract;
import com.portfolio.contracts.contract.domain.ContractStatus;
import com.portfolio.contracts.contract.infrastructure.ContractRepository;
import com.portfolio.contracts.installment.application.dto.InstallmentResponse;
import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import com.portfolio.contracts.installment.infrastructure.InstallmentRepository;
import com.portfolio.contracts.payment.application.dto.PaymentResponse;
import com.portfolio.contracts.payment.infrastructure.PaymentRepository;
import com.portfolio.contracts.shared.exception.ErrorCode;
import com.portfolio.contracts.shared.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class InstallmentService {

    private final InstallmentRepository installmentRepository;
    private final PaymentRepository paymentRepository;
    private final ContractRepository contractRepository;

    public InstallmentService(InstallmentRepository installmentRepository,
                              PaymentRepository paymentRepository,
                              ContractRepository contractRepository) {
        this.installmentRepository = installmentRepository;
        this.paymentRepository = paymentRepository;
        this.contractRepository = contractRepository;
    }

    @Transactional(readOnly = true)
    public InstallmentResponse get(UUID id) {
        Installment installment = installmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.INSTALLMENT_NOT_FOUND, "Installment not found."));
        BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(id);
        return InstallmentResponse.from(applyOverdueView(installment, paid), paid);
    }

    @Transactional(readOnly = true)
    public Page<InstallmentResponse> list(UUID contractId, UUID customerId, InstallmentStatus status, LocalDate dueDateFrom, LocalDate dueDateTo, Pageable pageable) {
        Page<Installment> page = installmentRepository.search(contractId, customerId, status, dueDateFrom, dueDateTo, pageable);
        return page.map(i -> {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            return InstallmentResponse.from(applyOverdueView(i, paid), paid);
        });
    }

    @Transactional(readOnly = true)
    public Page<InstallmentResponse> listOverdue(Pageable pageable) {
        Page<Installment> page = installmentRepository.findOverdue(LocalDate.now(), pageable);
        return page.map(i -> {
            BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(i.getId());
            return InstallmentResponse.from(applyOverdueView(i, paid), paid);
        });
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> listPayments(UUID installmentId, Pageable pageable) {
        installmentRepository.findById(installmentId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.INSTALLMENT_NOT_FOUND, "Installment not found."));
        return paymentRepository.findByInstallmentId(installmentId, pageable).map(PaymentResponse::from);
    }

    @Transactional
    public void refreshInstallmentStatus(Installment installment) {
        // RENEGOTIATED and CANCELLED are terminal states: the debt was moved to another
        // contract or the installment was cancelled. Recalculating from the payment
        // balance would reopen it and allow the same debt to be charged twice.
        if (installment.getStatus() == InstallmentStatus.RENEGOTIATED
                || installment.getStatus() == InstallmentStatus.CANCELLED) {
            return;
        }
        BigDecimal paid = paymentRepository.sumConfirmedByInstallmentId(installment.getId());
        BigDecimal outstanding = installment.getAmount().subtract(paid == null ? BigDecimal.ZERO : paid);
        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            installment.setStatus(InstallmentStatus.PAID);
        } else if (paid != null && paid.compareTo(BigDecimal.ZERO) > 0) {
            installment.setStatus(outstanding.compareTo(BigDecimal.ZERO) > 0 && installment.getDueDate().isBefore(LocalDate.now())
                    ? InstallmentStatus.OVERDUE : InstallmentStatus.PARTIALLY_PAID);
        } else if (installment.getDueDate().isBefore(LocalDate.now())) {
            installment.setStatus(InstallmentStatus.OVERDUE);
        } else {
            installment.setStatus(InstallmentStatus.PENDING);
        }
        installmentRepository.save(installment);
    }

    private Installment applyOverdueView(Installment i, BigDecimal paid) {
        if (i.getStatus() == InstallmentStatus.RENEGOTIATED || i.getStatus() == InstallmentStatus.CANCELLED || i.getStatus() == InstallmentStatus.PAID) {
            return i;
        }
        BigDecimal outstanding = i.getAmount().subtract(paid == null ? BigDecimal.ZERO : paid);
        if (outstanding.compareTo(BigDecimal.ZERO) > 0 && i.getDueDate().isBefore(LocalDate.now())) {
            i.setStatus(InstallmentStatus.OVERDUE);
        } else if (outstanding.compareTo(BigDecimal.ZERO) > 0 && paid != null && paid.compareTo(BigDecimal.ZERO) > 0) {
            i.setStatus(InstallmentStatus.PARTIALLY_PAID);
        } else if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            i.setStatus(InstallmentStatus.PAID);
        }
        return i;
    }
}
