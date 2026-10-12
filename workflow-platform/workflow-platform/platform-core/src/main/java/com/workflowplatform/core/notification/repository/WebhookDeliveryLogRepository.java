package com.workflowplatform.core.notification.repository;

import com.workflowplatform.core.notification.entity.WebhookDeliveryLogEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookDeliveryLogRepository
    extends JpaRepository<WebhookDeliveryLogEntity, UUID> {

  Page<WebhookDeliveryLogEntity> findByWebhookSubscriptionId(
      UUID webhookSubscriptionId, Pageable pageable);
}
