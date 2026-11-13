package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.WorkerLogBundleEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkerLogBundleRepository extends JpaRepository<WorkerLogBundleEntity, UUID> {

  List<WorkerLogBundleEntity> findByJobKeyOrderByCapturedAtDesc(Long jobKey);
}
