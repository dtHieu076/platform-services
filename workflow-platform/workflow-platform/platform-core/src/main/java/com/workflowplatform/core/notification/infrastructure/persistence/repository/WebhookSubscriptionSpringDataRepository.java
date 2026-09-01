package com.workflowplatform.core.notification.infrastructure.persistence.repository;

import com.workflowplatform.core.notification.infrastructure.persistence.entity.WebhookSubscriptionJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookSubscriptionSpringDataRepository extends JpaRepository<WebhookSubscriptionJpaEntity, UUID> {
}
