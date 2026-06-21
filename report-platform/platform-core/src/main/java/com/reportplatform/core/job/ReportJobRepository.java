package com.reportplatform.core.job;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportJobRepository extends JpaRepository<ReportJobEntity, UUID> {

    @Query("SELECT j FROM ReportJobEntity j WHERE j.tenant.id = :tenantId AND j.status != 'CANCELLED'")
    Page<ReportJobEntity> findActiveByTenant(@Param("tenantId") UUID tenantId, Pageable pageable);

    @Query("SELECT CASE WHEN COUNT(j) > 0 THEN true ELSE false END FROM ReportJobEntity j " +
            "WHERE j.tenant.id = :tenantId AND j.status IN ('PENDING', 'RESOLVING_DATA', 'PROCESSING', 'RENDERING', 'AWAITING_RETRY')")
    boolean existsActiveByTenant(@Param("tenantId") UUID tenantId);

    @Query("SELECT j FROM ReportJobEntity j WHERE j.correlationId = :correlationId AND j.status = 'RESOLVING_DATA'")
    Optional<ReportJobEntity> findWaitingByCorrelationId(@Param("correlationId") String correlationId);

    @Query("SELECT j FROM ReportJobEntity j WHERE j.id = :id AND j.tenant.id = :tenantId")
    Optional<ReportJobEntity> findByIdAndTenantId(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    @Query("SELECT j FROM ReportJobEntity j WHERE j.status = 'AWAITING_RETRY' AND j.updatedAt <= :now")
    Page<ReportJobEntity> findAwaitingRetry(@Param("now") Instant now, Pageable pageable);

    @Query("SELECT j FROM ReportJobEntity j WHERE " +
            "(:tenantId IS NULL OR j.tenant.id = :tenantId) AND " +
            "(:reportCode IS NULL OR j.reportDefinitionVersion.reportDefinition.reportCode = :reportCode) AND " +
            "(:status IS NULL OR j.status = :status) AND " +
            "(:from IS NULL OR j.createdAt >= :from) AND " +
            "(:to IS NULL OR j.createdAt <= :to)")
    Page<ReportJobEntity> findWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("reportCode") String reportCode,
            @Param("status") ReportJobEntity.JobStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);

    @Query("SELECT COUNT(j) FROM ReportJobEntity j WHERE j.tenant.id = :tenantId AND j.status IN ('PENDING', 'PROCESSING', 'RENDERING')")
    long countActiveByTenant(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(j) FROM ReportJobEntity j WHERE j.tenant.id = :tenantId AND j.createdAt >= :startOfDay")
    long countByTenantAndCreatedAfter(@Param("tenantId") UUID tenantId, @Param("startOfDay") Instant startOfDay);
}