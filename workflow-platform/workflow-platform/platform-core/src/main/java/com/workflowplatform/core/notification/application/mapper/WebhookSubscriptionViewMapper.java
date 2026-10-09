package com.workflowplatform.core.notification.application.mapper;

import com.workflowplatform.core.notification.application.view.WebhookSubscriptionView;
import com.workflowplatform.core.notification.domain.model.WebhookSubscription;
import org.springframework.stereotype.Component;

@Component
public final class WebhookSubscriptionViewMapper {
  public WebhookSubscriptionView toView(WebhookSubscription subscription) {
    return new WebhookSubscriptionView(
        subscription.id().value(),
        subscription.targetUrl().value(),
        subscription.eventTypes().stream().map(e -> e.value()).toList(),
        subscription.active(),
        subscription.createdAt());
  }
}
