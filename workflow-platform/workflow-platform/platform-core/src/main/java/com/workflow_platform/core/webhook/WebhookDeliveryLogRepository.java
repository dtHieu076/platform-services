package com.workflow_platform.core.webhook;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface WebhookDeliveryLogRepository extends JpaRepository<WebhookDeliveryLogEntity, UUID> {
    List<WebhookDeliveryLogEntity> findByWebhookSubscriptionId(UUID webhookSubscriptionId);
}
