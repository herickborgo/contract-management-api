package com.portfolio.contracts.contract.application.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public class ContractCreateRequest {
    @NotNull
    private UUID customerId;
    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal principalAmount;
    @NotNull
    @Min(1)
    private Integer installmentCount;
    @NotNull
    private LocalDate firstDueDate;
    @NotNull
    @DecimalMin(value = "0.0")
    private BigDecimal interestRate;

    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public BigDecimal getPrincipalAmount() { return principalAmount; }
    public void setPrincipalAmount(BigDecimal principalAmount) { this.principalAmount = principalAmount; }
    public Integer getInstallmentCount() { return installmentCount; }
    public void setInstallmentCount(Integer installmentCount) { this.installmentCount = installmentCount; }
    public LocalDate getFirstDueDate() { return firstDueDate; }
    public void setFirstDueDate(LocalDate firstDueDate) { this.firstDueDate = firstDueDate; }
    public BigDecimal getInterestRate() { return interestRate; }
    public void setInterestRate(BigDecimal interestRate) { this.interestRate = interestRate; }
}
