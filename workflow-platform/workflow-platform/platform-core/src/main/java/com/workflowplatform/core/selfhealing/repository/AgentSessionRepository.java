package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.enums.AgentSessionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.*;

public interface AgentSessionRepository extends JpaRepository<AgentSessionEntity, UUID> {

    Optional<AgentSessionEntity> findFirstByFailureIdAndStatusInOrderByCreatedAtDesc(
            UUID failureId, Collection<AgentSessionStatus> statuses);

    Optional<AgentSessionEntity> findFirstByFailureIdOrderByCreatedAtDesc(UUID failureId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(value = """
            SELECT s FROM AgentSessionEntity s
            WHERE s.status = :status
              AND (s.resumeAt IS NULL OR s.resumeAt <= :now)
            ORDER BY
              CASE WHEN s.leaseUntil IS NOT NULL AND s.leaseUntil < :now THEN 0 ELSE 1 END,
              s.createdAt ASC
            """)
    List<AgentSessionEntity> claimCandidates(
            @Param("status") AgentSessionStatus status,
            @Param("now") Instant now,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT s FROM AgentSessionEntity s WHERE s.status = :running AND s.leaseUntil < :now")
    List<AgentSessionEntity> findExpiredLeases(
            @Param("running") AgentSessionStatus running,
            @Param("now") Instant now);

    @Query("SELECT s FROM AgentSessionEntity s WHERE s.status IN :waiting AND s.resumeAt <= :now")
    List<AgentSessionEntity> findDueWaiting(
            @Param("waiting") Collection<AgentSessionStatus> waiting,
            @Param("now") Instant now);

    long countByEnvironmentIdAndStatusIn(UUID envId, Collection<AgentSessionStatus> statuses);

    List<AgentSessionEntity> findByFailureIdOrderByCreatedAtDesc(UUID failureId);

    List<AgentSessionEntity> findByEnvironmentIdAndStatusInOrderByCreatedAtDesc(
            UUID environmentId, Collection<AgentSessionStatus> statuses);

    @Query("""
            SELECT s FROM AgentSessionEntity s, FailureEntity f
            WHERE s.failureId = f.id
              AND s.environmentId = :envId
              AND s.outcome = :outcome
              AND f.fingerprint = :fingerprint
            ORDER BY s.endedAt DESC
            """)
    List<AgentSessionEntity> findVerifiedByEnvAndFingerprint(
            @Param("envId") UUID envId,
            @Param("fingerprint") String fingerprint,
            @Param("outcome") AgentOutcome outcome,
            org.springframework.data.domain.Pageable pageable);

    @Query("""
            SELECT s.failureId, COUNT(s)
            FROM AgentSessionEntity s
            WHERE s.failureId IN :failureIds
            GROUP BY s.failureId
            """)
    List<Object[]> countByFailureIds(@Param("failureIds") Collection<UUID> failureIds);

    @Query("""
            SELECT s FROM AgentSessionEntity s
            WHERE s.failureId IN :failureIds
              AND s.createdAt = (
                SELECT MAX(s2.createdAt) FROM AgentSessionEntity s2
                WHERE s2.failureId = s.failureId
              )
            """)
    List<AgentSessionEntity> findLatestForFailures(@Param("failureIds") Collection<UUID> failureIds);
}