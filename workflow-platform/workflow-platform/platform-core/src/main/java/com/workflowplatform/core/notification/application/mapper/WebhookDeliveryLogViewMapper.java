package com.workflowplatform.core.notification.application.mapper;

import com.workflowplatform.core.notification.application.view.WebhookDeliveryLogView;
import com.workflowplatform.core.notification.domain.model.WebhookDeliveryLog;
import org.springframework.stereotype.Component;

@Component
public final class WebhookDeliveryLogViewMapper {
  public WebhookDeliveryLogView toView(WebhookDeliveryLog log) {
    return new WebhookDeliveryLogView(
        log.id().value(),
        log.webhookSubscriptionId().value(),
        log.eventType().value(),
        log.status().name(),
        log.attemptCount(),
        log.errorMessage(),
        log.payload().value(),
        log.deliveredAt());
  }
}
