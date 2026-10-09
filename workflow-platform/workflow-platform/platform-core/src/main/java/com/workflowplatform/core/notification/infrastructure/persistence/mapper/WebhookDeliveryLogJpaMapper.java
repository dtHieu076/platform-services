package com.workflowplatform.core.notification.infrastructure.persistence.mapper;

import com.workflowplatform.core.notification.domain.model.WebhookDeliveryLog;
import com.workflowplatform.core.notification.domain.valueobject.*;
import com.workflowplatform.core.notification.infrastructure.persistence.entity.WebhookDeliveryLogJpaEntity;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public final class WebhookDeliveryLogJpaMapper {
  public WebhookDeliveryLogJpaEntity toEntity(WebhookDeliveryLog d) {
    var e = new WebhookDeliveryLogJpaEntity();
    e.id = d.id().value();
    e.environmentId = d.environmentId();
    e.webhookSubscriptionId = d.webhookSubscriptionId().value();
    e.eventType = d.eventType().value();
    e.payloadJson = d.payload().value().toString();
    e.status = d.status().name();
    e.attemptCount = d.attemptCount();
    e.errorMessage = d.errorMessage();
    e.deliveredAt = d.deliveredAt();
    return e;
  }

  public WebhookDeliveryLog toDomain(WebhookDeliveryLogJpaEntity e) {
    return new WebhookDeliveryLog(
        WebhookDeliveryLogId.of(e.id),
        e.environmentId,
        WebhookSubscriptionId.of(e.webhookSubscriptionId),
        WebhookEventType.of(e.eventType),
        NotificationPayload.of(Map.of()),
        WebhookDeliveryStatus.valueOf(e.status),
        e.attemptCount,
        e.errorMessage,
        e.deliveredAt);
  }
}
