package com.workflowplatform.core.notification.infrastructure.persistence.repository;

import com.workflowplatform.core.notification.infrastructure.persistence.entity.AlertRuleJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRuleSpringDataRepository extends JpaRepository<AlertRuleJpaEntity, UUID> {
}
