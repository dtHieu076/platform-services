package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.WorkerLogBundleEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkerLogBundleRepository extends JpaRepository<WorkerLogBundleEntity, UUID> {

  List<WorkerLogBundleEntity> findByJobKeyOrderByCapturedAtDesc(Long jobKey);

  @Query(
      """
      SELECT w FROM WorkerLogBundleEntity w
      WHERE w.jobKey IN :jobKeys
        AND w.capturedAt = (
          SELECT MAX(w2.capturedAt) FROM WorkerLogBundleEntity w2
          WHERE w2.jobKey = w.jobKey
        )
      """)
  List<WorkerLogBundleEntity> findLatestByJobKeyIn(@Param("jobKeys") Collection<Long> jobKeys);
}
