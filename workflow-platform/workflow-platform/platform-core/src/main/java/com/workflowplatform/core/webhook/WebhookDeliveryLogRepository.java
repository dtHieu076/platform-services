package com.workflowplatform.core.webhook;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for webhook_delivery_logs (delivery attempt history for UC-68).
 */
public interface WebhookDeliveryLogRepository extends JpaRepository<WebhookDeliveryLogEntity, UUID> {

    List<WebhookDeliveryLogEntity> findByWebhookSubscriptionIdOrderByDeliveredAtDesc(UUID webhookSubscriptionId);
}