package com.portfolio.contracts.payment.infrastructure;

import com.portfolio.contracts.payment.domain.IdempotencyRecord;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from IdempotencyRecord i where i.idempotencyKey = :key and i.operation = :operation")
    Optional<IdempotencyRecord> findForUpdate(@Param("key") String key, @Param("operation") String operation);

    Optional<IdempotencyRecord> findByIdempotencyKeyAndOperation(String key, String operation);
}
