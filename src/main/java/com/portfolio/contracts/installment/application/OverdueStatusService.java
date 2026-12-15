package com.portfolio.contracts.installment.application;

import com.portfolio.contracts.contract.application.ContractService;
import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import com.portfolio.contracts.installment.infrastructure.InstallmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class OverdueStatusService {

    private static final Logger log = LoggerFactory.getLogger(OverdueStatusService.class);

    private final InstallmentRepository installmentRepository;
    private final ContractService contractService;

    public OverdueStatusService(InstallmentRepository installmentRepository, ContractService contractService) {
        this.installmentRepository = installmentRepository;
        this.contractService = contractService;
    }

    @Transactional
    public int markOverdueInstallments() {
        LocalDate today = LocalDate.now();
        List<Installment> overdue = installmentRepository.findCandidatesForOverdue(today);
        Set<UUID> contractIds = new HashSet<UUID>();
        int changed = 0;
        for (Installment installment : overdue) {
            if (installment.getStatus() == InstallmentStatus.PENDING || installment.getStatus() == InstallmentStatus.PARTIALLY_PAID) {
                installment.setStatus(InstallmentStatus.OVERDUE);
                installmentRepository.save(installment);
                contractIds.add(installment.getContractId());
                changed++;
            }
        }
        for (UUID contractId : contractIds) {
            contractService.recalculateContractStatus(contractId);
        }
        if (changed > 0) {
            log.info("Marked {} installments as OVERDUE across {} contracts", changed, contractIds.size());
        }
        return changed;
    }
}
