package com.portfolio.contracts.payment.infrastructure;

import com.portfolio.contracts.payment.domain.Payment;
import com.portfolio.contracts.payment.domain.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.*;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Page<Payment> findByInstallmentId(UUID installmentId, Pageable pageable);
    List<Payment> findByInstallmentIdAndStatus(UUID installmentId, PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") UUID id);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.installmentId = :installmentId and p.status = 'CONFIRMED'")
    BigDecimal sumConfirmedByInstallmentId(@Param("installmentId") UUID installmentId);
}
