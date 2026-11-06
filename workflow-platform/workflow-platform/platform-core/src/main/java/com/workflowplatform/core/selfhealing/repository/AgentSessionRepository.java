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

    // Claim batch — SKIP LOCKED để nhiều runner không tranh nhau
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

    // Phiên có lease hết hạn (crash runner)
    @Query("SELECT s FROM AgentSessionEntity s WHERE s.status = :running AND s.leaseUntil < :now")
    List<AgentSessionEntity> findExpiredLeases(
            @Param("running") AgentSessionStatus running,
            @Param("now") Instant now);

    // WAITING với resume_at đến hạn
    @Query("SELECT s FROM AgentSessionEntity s WHERE s.status IN :waiting AND s.resumeAt <= :now")
    List<AgentSessionEntity> findDueWaiting(
            @Param("waiting") Collection<AgentSessionStatus> waiting,
            @Param("now") Instant now);

    long countByEnvironmentIdAndStatusIn(UUID envId, Collection<AgentSessionStatus> statuses);

    List<AgentSessionEntity> findByFailureIdOrderByCreatedAtDesc(UUID failureId);

    /** CaseMemory: phiên đã kiểm chứng thành công của cùng env + fingerprint. */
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
}