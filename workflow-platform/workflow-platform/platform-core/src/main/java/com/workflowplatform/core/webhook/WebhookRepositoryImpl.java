package com.workflowplatform.core.webhook;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Default implementation of {@link WebhookRepositoryCustom}.
 */
@Repository
@RequiredArgsConstructor
public class WebhookRepositoryImpl implements WebhookRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<WebhookSubscriptionEntity> findActiveMatchingEventType(String environmentId, String eventType) {
        // Step 1: Resolve environment string format safely to UUID type
        UUID parsedEnvironmentId;
        try {
            parsedEnvironmentId = UUID.fromString(environmentId);
        } catch (Exception ex) {
            return List.of();
        }

        // Step 2: Fetch active subscriptions and match target event types
        TypedQuery<WebhookSubscriptionEntity> query = entityManager.createQuery(
                "SELECT w FROM WebhookSubscriptionEntity w WHERE w.environmentId = :environmentId AND w.enabled = true",
                WebhookSubscriptionEntity.class)
                .setParameter("environmentId", parsedEnvironmentId);

        return query.getResultList().stream()
                .filter(w -> w.getEventTypes() != null && w.getEventTypes().contains(eventType))
                .toList();
    }
}