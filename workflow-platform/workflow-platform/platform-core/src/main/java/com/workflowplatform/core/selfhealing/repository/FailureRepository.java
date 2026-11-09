package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureStatus;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface FailureRepository
        extends JpaRepository<FailureEntity, UUID>, JpaSpecificationExecutor<FailureEntity> {

    Optional<FailureEntity> findFirstByFingerprintAndStatusInOrderByDetectedAtDesc(
            String fingerprint, Collection<FailureStatus> statuses);

    List<FailureEntity> findByStatusIn(Collection<FailureStatus> statuses);

    long countByEnvironmentIdAndStatusIn(UUID environmentId, Collection<FailureStatus> statuses);

    List<FailureEntity> findByStatusInOrderByDetectedAtAsc(
            Collection<FailureStatus> statuses, Pageable pageable);

    long countByEnvironmentIdAndStatus(UUID environmentId, FailureStatus status);

    @Query("""
            SELECT f FROM FailureEntity f
            WHERE f.status = com.workflowplatform.core.selfhealing.domain.enums.FailureStatus.DETECTED
              AND EXISTS (
                SELECT 1 FROM SelfHealingEnvironmentConfigEntity c
                WHERE c.environmentId = f.environmentId
                  AND c.selfhealingEnabled = true
              )
            ORDER BY f.detectedAt ASC
            """)
    List<FailureEntity> findDetectedOfEnabledEnvs(Pageable pageable);

    @Query("""
            SELECT f FROM FailureEntity f
            WHERE f.environmentId = :envId
              AND f.elementId = :elementId
              AND f.status IN :statuses
            """)
    List<FailureEntity> findActiveByElement(
            @Param("envId") UUID envId,
            @Param("elementId") String elementId,
            @Param("statuses") Collection<FailureStatus> statuses);

    default Optional<FailureEntity> findActiveByInstanceAndElement(
            UUID envId, UUID instanceId, String elementId, Collection<FailureStatus> statuses) {
        if (envId == null || instanceId == null || elementId == null)
            return Optional.empty();
        return findActiveByElement(envId, elementId, statuses).stream()
                .filter(f -> f.getAffectedInstanceIds() != null
                        && f.getAffectedInstanceIds().contains(instanceId))
                .findFirst();
    }

    long countByFingerprintAndDetectedAtAfter(String fingerprint, Instant after);

    // ═══════════════════════════════════════════════════════════
    // NEW — Queries cho dashboard summary
    // ═══════════════════════════════════════════════════════════
    @Query("""
            SELECT COUNT(f) FROM FailureEntity f
            WHERE f.environmentId = :envId
              AND f.status = com.workflowplatform.core.selfhealing.domain.enums.FailureStatus.RESOLVED
              AND f.resolvedAt > :since
            """)
    long countResolvedSince(@Param("envId") UUID environmentId, @Param("since") Instant since);

    @Query("""
            SELECT f FROM FailureEntity f
            WHERE f.environmentId = :envId
              AND f.status = com.workflowplatform.core.selfhealing.domain.enums.FailureStatus.RESOLVED
              AND f.resolvedAt > :since
              AND f.detectedAt IS NOT NULL
              AND f.resolvedAt IS NOT NULL
            """)
    List<FailureEntity> findResolvedSince(
            @Param("envId") UUID environmentId, @Param("since") Instant since);
}