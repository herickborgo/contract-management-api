package com.portfolio.contracts.contract.application.dto;

import com.portfolio.contracts.contract.domain.Contract;
import com.portfolio.contracts.contract.domain.ContractStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class ContractResponse {
    private UUID id;
    private UUID customerId;
    private UUID parentContractId;
    private String contractNumber;
    private BigDecimal principalAmount;
    private BigDecimal interestRate;
    private Integer installmentCount;
    private ContractStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ContractResponse from(Contract c) {
        ContractResponse r = new ContractResponse();
        r.id = c.getId();
        r.customerId = c.getCustomerId();
        r.parentContractId = c.getParentContractId();
        r.contractNumber = c.getContractNumber();
        r.principalAmount = c.getPrincipalAmount();
        r.interestRate = c.getInterestRate();
        r.installmentCount = c.getInstallmentCount();
        r.status = c.getStatus();
        r.createdAt = c.getCreatedAt();
        r.updatedAt = c.getUpdatedAt();
        return r;
    }
    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public UUID getParentContractId() { return parentContractId; }
    public String getContractNumber() { return contractNumber; }
    public BigDecimal getPrincipalAmount() { return principalAmount; }
    public BigDecimal getInterestRate() { return interestRate; }
    public Integer getInstallmentCount() { return installmentCount; }
    public ContractStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
