package com.portfolio.contracts.customer.application.dto;

import com.portfolio.contracts.customer.domain.CustomerStatus;
import jakarta.validation.constraints.NotNull;

public class CustomerStatusUpdateRequest {
    @NotNull
    private CustomerStatus status;
    public CustomerStatus getStatus() { return status; }
    public void setStatus(CustomerStatus status) { this.status = status; }
}
