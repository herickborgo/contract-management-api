package com.portfolio.contracts.contract.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class ContractBalanceResponse {
    private UUID contractId;
    private BigDecimal principalAmount;
    private BigDecimal totalPaid;
    private BigDecimal outstandingBalance;
    private long paidInstallments;
    private long openInstallments;

    public ContractBalanceResponse(UUID contractId, BigDecimal principalAmount, BigDecimal totalPaid, BigDecimal outstandingBalance, long paidInstallments, long openInstallments) {
        this.contractId = contractId;
        this.principalAmount = principalAmount;
        this.totalPaid = totalPaid;
        this.outstandingBalance = outstandingBalance;
        this.paidInstallments = paidInstallments;
        this.openInstallments = openInstallments;
    }
    public UUID getContractId() { return contractId; }
    public BigDecimal getPrincipalAmount() { return principalAmount; }
    public BigDecimal getTotalPaid() { return totalPaid; }
    public BigDecimal getOutstandingBalance() { return outstandingBalance; }
    public long getPaidInstallments() { return paidInstallments; }
    public long getOpenInstallments() { return openInstallments; }
}
