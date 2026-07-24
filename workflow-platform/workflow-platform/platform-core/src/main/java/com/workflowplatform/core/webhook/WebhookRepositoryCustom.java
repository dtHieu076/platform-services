package com.workflowplatform.core.webhook;

import java.util.List;

/** Custom fragment for WebhookRepository. */
public interface WebhookRepositoryCustom {

    /**
     * WebhookDispatcher: finds every active subscription for the given environment
     * (passed as its string form, since it is read back from a deserialized domain-event map)
     * whose event_types column contains the given event type.
     */
    List<WebhookSubscriptionEntity> findActiveMatchingEventType(String environmentId, String eventType);
}
