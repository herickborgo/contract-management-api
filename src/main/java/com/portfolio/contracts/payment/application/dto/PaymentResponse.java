package com.portfolio.contracts.payment.application.dto;

import com.portfolio.contracts.payment.domain.Payment;
import com.portfolio.contracts.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class PaymentResponse {
    private UUID id;
    private UUID installmentId;
    private BigDecimal amount;
    private OffsetDateTime paymentDate;
    private String externalReference;
    private PaymentStatus status;
    private OffsetDateTime createdAt;

    public static PaymentResponse from(Payment p) {
        PaymentResponse r = new PaymentResponse();
        r.id = p.getId();
        r.installmentId = p.getInstallmentId();
        r.amount = p.getAmount();
        r.paymentDate = p.getPaymentDate();
        r.externalReference = p.getExternalReference();
        r.status = p.getStatus();
        r.createdAt = p.getCreatedAt();
        return r;
    }
    public UUID getId() { return id; }
    public UUID getInstallmentId() { return installmentId; }
    public BigDecimal getAmount() { return amount; }
    public OffsetDateTime getPaymentDate() { return paymentDate; }
    public String getExternalReference() { return externalReference; }
    public PaymentStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
