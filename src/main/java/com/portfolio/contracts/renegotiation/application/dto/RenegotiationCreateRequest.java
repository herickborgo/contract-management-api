package com.portfolio.contracts.renegotiation.application.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class RenegotiationCreateRequest {
    @NotNull
    @Min(1)
    private Integer installmentCount;
    @NotNull
    private LocalDate firstDueDate;
    @NotNull
    @DecimalMin(value = "0.0")
    private BigDecimal interestRate;

    public Integer getInstallmentCount() { return installmentCount; }
    public void setInstallmentCount(Integer installmentCount) { this.installmentCount = installmentCount; }
    public LocalDate getFirstDueDate() { return firstDueDate; }
    public void setFirstDueDate(LocalDate firstDueDate) { this.firstDueDate = firstDueDate; }
    public BigDecimal getInterestRate() { return interestRate; }
    public void setInterestRate(BigDecimal interestRate) { this.interestRate = interestRate; }
}
