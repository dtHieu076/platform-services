package com.workflowplatform.core.webhook;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/** Repository for webhook_subscriptions (UC-68). */
public interface WebhookRepository extends JpaRepository<WebhookSubscriptionEntity, UUID>, WebhookRepositoryCustom {

    Page<WebhookSubscriptionEntity> findByEnvironmentId(UUID environmentId, Pageable pageable);

    Optional<WebhookSubscriptionEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
}
