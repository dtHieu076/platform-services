package com.workflow_platform.core.webhook;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface WebhookSubscriptionRepository extends JpaRepository<WebhookSubscriptionEntity, UUID> {
    List<WebhookSubscriptionEntity> findByEnvironmentIdAndIsEnabledTrue(UUID environmentId);
}
