package com.workflowplatform.core.selfhealing.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.WorkerLogBundleEntity;

public interface WorkerLogBundleRepository extends JpaRepository<WorkerLogBundleEntity, UUID> {

  List<WorkerLogBundleEntity> findByJobKeyOrderByCapturedAtDesc(Long jobKey);
}
