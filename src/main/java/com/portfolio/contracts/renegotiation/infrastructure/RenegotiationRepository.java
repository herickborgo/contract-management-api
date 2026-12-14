package com.portfolio.contracts.renegotiation.infrastructure;

import com.portfolio.contracts.renegotiation.domain.Renegotiation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RenegotiationRepository extends JpaRepository<Renegotiation, UUID> {
    Optional<Renegotiation> findByOriginalContractId(UUID originalContractId);
    Optional<Renegotiation> findByNewContractId(UUID newContractId);
    Page<Renegotiation> findByOriginalContractIdOrNewContractId(UUID originalContractId, UUID newContractId, Pageable pageable);
}
