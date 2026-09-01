package com.workflowplatform.core.notification.infrastructure.persistence.repository;

import com.workflowplatform.core.notification.infrastructure.persistence.entity.WebhookDeliveryLogJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookDeliveryLogSpringDataRepository extends JpaRepository<WebhookDeliveryLogJpaEntity, UUID> {
}
