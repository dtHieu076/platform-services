package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceGroundTruthEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerformanceGroundTruthRepository
    extends JpaRepository<PerformanceGroundTruthEntity, UUID> {

  List<PerformanceGroundTruthEntity> findByElementIdAndTimeWindowStartBetween(
      String elementId, Instant from, Instant to);
}
