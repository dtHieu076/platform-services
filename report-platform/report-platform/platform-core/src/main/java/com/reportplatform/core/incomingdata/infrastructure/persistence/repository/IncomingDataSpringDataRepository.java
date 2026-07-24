package com.reportplatform.core.incomingdata.infrastructure.persistence.repository;

import com.reportplatform.core.incomingdata.infrastructure.persistence.entity.IncomingDataJpaEntity;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IncomingDataSpringDataRepository extends JpaRepository<IncomingDataJpaEntity, UUID> {

    Optional<IncomingDataJpaEntity> findFirstByTenantIdAndCorrelationIdOrderByReceivedAtDesc(
            UUID tenantId, String correlationId);

    @Query("""
           SELECT COUNT(d) > 0 FROM IncomingDataJpaEntity d
            WHERE d.tenantId = :tenantId
              AND d.correlationId = :correlationId
              AND d.status IN ('PENDING', 'CLAIMED')
           """)
    boolean existsActive(@Param("tenantId") UUID tenantId,
                         @Param("correlationId") String correlationId);

    @Query("""
           SELECT d FROM IncomingDataJpaEntity d
            WHERE d.status = 'PENDING' AND d.expiresAt <= :now
            ORDER BY d.expiresAt ASC
           """)
    List<IncomingDataJpaEntity> findExpiredPending(@Param("now") Instant now, Pageable pageable);
}
