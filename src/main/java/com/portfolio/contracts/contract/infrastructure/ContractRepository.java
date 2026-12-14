package com.portfolio.contracts.contract.infrastructure;

import com.portfolio.contracts.contract.domain.Contract;
import com.portfolio.contracts.contract.domain.ContractStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ContractRepository extends JpaRepository<Contract, UUID> {
    boolean existsByContractNumber(String contractNumber);
    Page<Contract> findByCustomerId(UUID customerId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contract c where c.id = :id")
    Optional<Contract> findByIdForUpdate(@Param("id") UUID id);

    @Query("select c from Contract c where (:customerId is null or c.customerId = :customerId) " +
            "and (:status is null or c.status = :status) " +
            "and (:contractNumber is null or c.contractNumber = :contractNumber) " +
            "and (:createdFrom is null or c.createdAt >= :createdFrom) " +
            "and (:createdTo is null or c.createdAt <= :createdTo)")
    Page<Contract> search(@Param("customerId") UUID customerId,
                          @Param("status") ContractStatus status,
                          @Param("contractNumber") String contractNumber,
                          @Param("createdFrom") OffsetDateTime createdFrom,
                          @Param("createdTo") OffsetDateTime createdTo,
                          Pageable pageable);
}
