package com.workflowplatform.core.notification.domain.policy;

import com.workflowplatform.core.notification.domain.model.WebhookSubscription;
import org.springframework.stereotype.Component;

@Component
public final class WebhookSubscriptionPolicy {
  public void validate(WebhookSubscription subscription) {
    if (subscription == null
        || subscription.environmentId() == null
        || subscription.targetUrl() == null) {
      throw new IllegalArgumentException("webhook subscription requires environment and targetUrl");
    }
  }
}
