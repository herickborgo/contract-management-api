package com.portfolio.contracts.renegotiation.application.dto;

import com.portfolio.contracts.renegotiation.domain.Renegotiation;
import com.portfolio.contracts.renegotiation.domain.RenegotiationStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class RenegotiationResponse {
    private UUID id;
    private UUID originalContractId;
    private UUID newContractId;
    private BigDecimal originalBalance;
    private BigDecimal newContractAmount;
    private RenegotiationStatus status;
    private OffsetDateTime createdAt;

    public static RenegotiationResponse from(Renegotiation r) {
        RenegotiationResponse resp = new RenegotiationResponse();
        resp.id = r.getId();
        resp.originalContractId = r.getOriginalContractId();
        resp.newContractId = r.getNewContractId();
        resp.originalBalance = r.getOriginalBalance();
        resp.newContractAmount = r.getNewContractAmount();
        resp.status = r.getStatus();
        resp.createdAt = r.getCreatedAt();
        return resp;
    }
    public UUID getId() { return id; }
    public UUID getOriginalContractId() { return originalContractId; }
    public UUID getNewContractId() { return newContractId; }
    public BigDecimal getOriginalBalance() { return originalBalance; }
    public BigDecimal getNewContractAmount() { return newContractAmount; }
    public RenegotiationStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
