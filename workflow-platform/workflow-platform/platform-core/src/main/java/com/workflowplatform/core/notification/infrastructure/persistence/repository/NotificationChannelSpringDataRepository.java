package com.workflowplatform.core.notification.infrastructure.persistence.repository;

import com.workflowplatform.core.notification.infrastructure.persistence.entity.NotificationChannelJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationChannelSpringDataRepository extends JpaRepository<NotificationChannelJpaEntity, UUID> {
}
