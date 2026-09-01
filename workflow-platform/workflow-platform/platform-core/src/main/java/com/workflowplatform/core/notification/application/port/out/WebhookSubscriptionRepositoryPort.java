package com.workflowplatform.core.notification.application.port.out;

import com.workflowplatform.core.notification.application.query.ListWebhookSubscriptionsQuery;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionPageView;
import com.workflowplatform.core.notification.domain.model.WebhookSubscription;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookSubscriptionRepositoryPort {
    WebhookSubscription save(WebhookSubscription subscription);
    Optional<WebhookSubscription> findById(UUID id);
    List<WebhookSubscription> findActiveByEventType(UUID environmentId, String eventType);
    void delete(UUID id);
    WebhookSubscriptionPageView list(ListWebhookSubscriptionsQuery query);
}
