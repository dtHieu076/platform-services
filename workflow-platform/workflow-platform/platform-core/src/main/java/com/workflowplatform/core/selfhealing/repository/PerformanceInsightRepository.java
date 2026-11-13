package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import com.workflowplatform.core.selfhealing.domain.performance.enums.PerformanceInsightStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PerformanceInsightRepository
    extends JpaRepository<PerformanceInsightEntity, UUID>,
        JpaSpecificationExecutor<PerformanceInsightEntity> {

  List<PerformanceInsightEntity> findByStatusOrderByCreatedAtDesc(PerformanceInsightStatus status);

  List<PerformanceInsightEntity> findByElementIdAndCreatedAtBetween(
      String elementId, Instant from, Instant to);

  Optional<PerformanceInsightEntity> findByDedupKeyAndStatusIn(
      String dedupKey, List<PerformanceInsightStatus> statuses);

  @Query(
      """
      SELECT i FROM PerformanceInsightEntity i
      WHERE i.environmentId = :envId
        AND i.status IN :statuses
      """)
  List<PerformanceInsightEntity> findActiveInEnv(
      @Param("envId") UUID envId, @Param("statuses") Collection<PerformanceInsightStatus> statuses);
}
