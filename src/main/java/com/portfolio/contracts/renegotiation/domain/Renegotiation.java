package com.portfolio.contracts.renegotiation.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "renegotiations")
public class Renegotiation {
    @Id
    private UUID id;
    @Column(name = "original_contract_id", nullable = false)
    private UUID originalContractId;
    @Column(name = "new_contract_id", nullable = false)
    private UUID newContractId;
    @Column(name = "original_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal originalBalance;
    @Column(name = "new_contract_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal newContractAmount;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RenegotiationStatus status;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (status == null) status = RenegotiationStatus.CREATED;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOriginalContractId() { return originalContractId; }
    public void setOriginalContractId(UUID originalContractId) { this.originalContractId = originalContractId; }
    public UUID getNewContractId() { return newContractId; }
    public void setNewContractId(UUID newContractId) { this.newContractId = newContractId; }
    public BigDecimal getOriginalBalance() { return originalBalance; }
    public void setOriginalBalance(BigDecimal originalBalance) { this.originalBalance = originalBalance; }
    public BigDecimal getNewContractAmount() { return newContractAmount; }
    public void setNewContractAmount(BigDecimal newContractAmount) { this.newContractAmount = newContractAmount; }
    public RenegotiationStatus getStatus() { return status; }
    public void setStatus(RenegotiationStatus status) { this.status = status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
