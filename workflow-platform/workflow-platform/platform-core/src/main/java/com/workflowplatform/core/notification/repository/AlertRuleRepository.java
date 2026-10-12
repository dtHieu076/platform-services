package com.workflowplatform.core.notification.repository;

import com.workflowplatform.core.notification.entity.AlertRuleEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRuleRepository extends JpaRepository<AlertRuleEntity, UUID> {

  Page<AlertRuleEntity> findByEnvironmentId(UUID environmentId, Pageable pageable);
}
