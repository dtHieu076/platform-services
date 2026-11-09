package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.AgentStepEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface AgentStepRepository extends JpaRepository<AgentStepEntity, UUID> {
    List<AgentStepEntity> findBySessionIdOrderBySeqAsc(UUID sessionId);

    long countBySessionId(UUID sessionId);

    Optional<AgentStepEntity> findFirstBySessionIdAndEvidenceRef(UUID sessionId, String evidenceRef);

    /**
    * Batch aggregate: với mỗi failureId, trả về tổng sessions + status/outcome của session gần nhất.
    * Dùng cho Failure Inbox list — hiển thị badge "Agent đã chạy N lần".
    */
    @Query("""
            SELECT s.failureId, COUNT(s),
                   MAX(s.createdAt)
            FROM AgentSessionEntity s
            WHERE s.failureId IN :failureIds
            GROUP BY s.failureId
            """)
    List<Object[]> countByFailureIds(@Param("failureIds") Collection<UUID> failureIds);

    /**
     * Lấy session mới nhất của mỗi failure trong list.
     */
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