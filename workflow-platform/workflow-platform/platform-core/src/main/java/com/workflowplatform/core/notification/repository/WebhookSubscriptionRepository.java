package com.workflowplatform.core.notification.repository;

import com.workflowplatform.core.notification.entity.WebhookSubscriptionEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookSubscriptionRepository
    extends JpaRepository<WebhookSubscriptionEntity, UUID> {

  Page<WebhookSubscriptionEntity> findByEnvironmentId(UUID environmentId, Pageable pageable);

  List<WebhookSubscriptionEntity> findByEnvironmentIdAndActiveTrue(UUID environmentId);
}
