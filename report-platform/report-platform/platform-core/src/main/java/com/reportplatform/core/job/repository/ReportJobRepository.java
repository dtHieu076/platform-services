// Path: report-platform/platform-core/src/main/java/com/reportplatform/core/job/repository/ReportJobRepository.java

package com.reportplatform.core.job.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.reportplatform.core.job.entity.ReportJobEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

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

        @Query("SELECT j FROM ReportJobEntity j INNER JOIN RetryAttemptEntity ra ON ra.job.id = j.id WHERE j.status = 'AWAITING_RETRY' AND ra.nextRetryAt <= :now")
        Page<ReportJobEntity> findAwaitingRetry(@Param("now") Instant now, Pageable pageable);

        @Query("SELECT j FROM ReportJobEntity j " +
                        "LEFT JOIN FETCH j.tenant " +
                        "LEFT JOIN FETCH j.reportDefinitionVersion rdv " +
                        "LEFT JOIN FETCH rdv.reportDefinition " +
                        "WHERE " +
                        "(:tenantId IS NULL OR j.tenant.id = :tenantId) AND " +
                        "(:reportCode IS NULL OR rdv.reportDefinition.reportCode = :reportCode) AND " +
                        "(:status IS NULL OR j.status = :status) AND " +
                        "(cast(:from as Instant) IS NULL OR j.createdAt >= :from) AND " +
                        "(cast(:to as Instant) IS NULL OR j.createdAt <= :to)")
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

        // --- BỔ SUNG TRUY VẤN LỌC CÁC TIẾN TRÌNH ĐANG CHẠY CHƯA KẾT THÚC
        // (NON-TERMINAL) --- [1]
        @Query("SELECT j FROM ReportJobEntity j WHERE j.tenant.id = :tenantId " +
                        "AND j.status NOT IN (" +
                        "com.reportplatform.core.job.entity.ReportJobEntity.JobStatus.SUCCESS, " +
                        "com.reportplatform.core.job.entity.ReportJobEntity.JobStatus.FAILED, " +
                        "com.reportplatform.core.job.entity.ReportJobEntity.JobStatus.CANCELLED)")
        java.util.List<ReportJobEntity> findNonTerminalJobsByTenant(@Param("tenantId") UUID tenantId);
}