package com.portfolio.contracts.installment.infrastructure;

import com.portfolio.contracts.installment.domain.Installment;
import com.portfolio.contracts.installment.domain.InstallmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.*;

public interface InstallmentRepository extends JpaRepository<Installment, UUID> {
    List<Installment> findByContractIdOrderByInstallmentNumberAsc(UUID contractId);
    Page<Installment> findByContractId(UUID contractId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Installment i where i.id = :id")
    Optional<Installment> findByIdForUpdate(@Param("id") UUID id);

    @Query("select i from Installment i, com.portfolio.contracts.contract.domain.Contract c " +
            "where c.id = i.contractId " +
            "and (:contractId is null or i.contractId = :contractId) " +
            "and (:customerId is null or c.customerId = :customerId) " +
            "and (:status is null or i.status = :status) " +
            "and (:dueDateFrom is null or i.dueDate >= :dueDateFrom) " +
            "and (:dueDateTo is null or i.dueDate <= :dueDateTo)")
    Page<Installment> search(@Param("contractId") UUID contractId,
                             @Param("customerId") UUID customerId,
                             @Param("status") InstallmentStatus status,
                             @Param("dueDateFrom") LocalDate dueDateFrom,
                             @Param("dueDateTo") LocalDate dueDateTo,
                             Pageable pageable);

    @Query("select i from Installment i where i.status in ('PENDING','PARTIALLY_PAID','OVERDUE') and i.dueDate < :today")
    Page<Installment> findOverdue(@Param("today") LocalDate today, Pageable pageable);

    @Query("select i from Installment i where i.status in ('PENDING','PARTIALLY_PAID') and i.dueDate < :today")
    List<Installment> findCandidatesForOverdue(@Param("today") LocalDate today);
}
