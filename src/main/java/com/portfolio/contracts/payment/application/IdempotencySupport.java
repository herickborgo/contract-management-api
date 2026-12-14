package com.portfolio.contracts.payment.application;

import com.portfolio.contracts.payment.domain.IdempotencyRecord;
import com.portfolio.contracts.payment.infrastructure.IdempotencyRecordRepository;
import com.portfolio.contracts.shared.exception.ConflictException;
import com.portfolio.contracts.shared.exception.ErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

@Component
public class IdempotencySupport {

    private final IdempotencyRecordRepository repository;

    public IdempotencySupport(IdempotencyRecordRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IdempotencyRecord acquire(String key, String operation, String requestHash) {
        Optional<IdempotencyRecord> existing = repository.findForUpdate(key, operation);
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();
            validate(record, requestHash);
            return record;
        }
        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(key);
        record.setOperation(operation);
        record.setRequestHash(requestHash);
        record.setStatus("IN_PROGRESS");
        try {
            return repository.saveAndFlush(record);
        } catch (DataIntegrityViolationException e) {
            IdempotencyRecord concurrent = repository.findForUpdate(key, operation)
                    .orElseThrow(() -> e);
            validate(concurrent, requestHash);
            return concurrent;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(String key, String operation, int responseStatus, String responseBody) {
        IdempotencyRecord record = repository.findForUpdate(key, operation)
                .orElseThrow(() -> new IllegalStateException("Idempotency record not found for completion"));
        record.setStatus("COMPLETED");
        record.setResponseStatus(responseStatus);
        record.setResponseBody(responseBody);
        record.setCompletedAt(OffsetDateTime.now());
        repository.save(record);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void abort(String key, String operation) {
        repository.findForUpdate(key, operation).ifPresent(record -> {
            if ("IN_PROGRESS".equals(record.getStatus())) {
                repository.delete(record);
            }
        });
    }

    private void validate(IdempotencyRecord record, String requestHash) {
        if (!record.getRequestHash().equals(requestHash)) {
            throw new ConflictException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT,
                    "Idempotency-Key was already used with a different request payload.");
        }
        if ("IN_PROGRESS".equals(record.getStatus())) {
            throw new ConflictException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT,
                    "A request with this Idempotency-Key is already in progress.");
        }
    }
}
