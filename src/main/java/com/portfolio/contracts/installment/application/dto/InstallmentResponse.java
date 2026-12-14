package com.portfolio.contracts.installment.application.dto;

import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public class InstallmentResponse {
    private UUID id;
    private UUID contractId;
    private Integer installmentNumber;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    private BigDecimal outstandingAmount;
    private LocalDate dueDate;
    private InstallmentStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static InstallmentResponse from(Installment i, BigDecimal paidAmount) {
        InstallmentResponse r = new InstallmentResponse();
        r.id = i.getId();
        r.contractId = i.getContractId();
        r.installmentNumber = i.getInstallmentNumber();
        r.amount = i.getAmount();
        r.paidAmount = paidAmount == null ? BigDecimal.ZERO : paidAmount;
        r.outstandingAmount = i.getAmount().subtract(r.paidAmount);
        if (r.outstandingAmount.compareTo(BigDecimal.ZERO) < 0) r.outstandingAmount = BigDecimal.ZERO;
        r.dueDate = i.getDueDate();
        r.status = i.getStatus();
        r.createdAt = i.getCreatedAt();
        r.updatedAt = i.getUpdatedAt();
        return r;
    }
    public UUID getId() { return id; }
    public UUID getContractId() { return contractId; }
    public Integer getInstallmentNumber() { return installmentNumber; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public BigDecimal getOutstandingAmount() { return outstandingAmount; }
    public LocalDate getDueDate() { return dueDate; }
    public InstallmentStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
