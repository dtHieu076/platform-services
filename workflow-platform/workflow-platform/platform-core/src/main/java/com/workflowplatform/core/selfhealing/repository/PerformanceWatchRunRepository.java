package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceWatchRunEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerformanceWatchRunRepository
    extends JpaRepository<PerformanceWatchRunEntity, UUID> {

  Optional<PerformanceWatchRunEntity> findFirstByOrderByStartedAtDesc();

  long deleteByCreatedAtBefore(Instant cutoff);
}
