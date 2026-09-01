package com.workflowplatform.core.notification.infrastructure.persistence.repository;

import com.workflowplatform.core.notification.infrastructure.persistence.entity.AlertNotificationJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertNotificationSpringDataRepository extends JpaRepository<AlertNotificationJpaEntity, UUID> {
}
