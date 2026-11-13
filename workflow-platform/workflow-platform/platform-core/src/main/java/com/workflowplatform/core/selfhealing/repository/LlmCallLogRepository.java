package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.LlmCallLogEntity;
import com.workflowplatform.core.selfhealing.domain.platform.enums.LlmCallOutcome;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LlmCallLogRepository extends JpaRepository<LlmCallLogEntity, UUID> {

  List<LlmCallLogEntity> findByFailureIdOrderByOccurredAtDesc(UUID failureId);

  long countByOutcomeAndOccurredAtAfter(LlmCallOutcome outcome, Instant after);

  long countByOccurredAtAfter(Instant after);

  @Query(
      value =
          """
          SELECT date_trunc('day', occurred_at) AS bucket,
                 COUNT(*)                                    AS calls,
                 COUNT(*) FILTER (
                   WHERE outcome IN ('SCHEMA_INVALID', 'EVIDENCE_INVALID')
                 )                                            AS invalid
          FROM llm_call_logs
          WHERE occurred_at >= :since
            AND (:environmentId IS NULL OR environment_id = :environmentId)
          GROUP BY date_trunc('day', occurred_at)
          ORDER BY bucket ASC
          """,
      nativeQuery = true)
  List<Object[]> dailyTrend(
      @Param("since") Instant since, @Param("environmentId") UUID environmentId);
}
