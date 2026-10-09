package com.workflowplatform.core.notification.infrastructure.persistence.mapper;

import com.workflowplatform.core.notification.domain.model.WebhookSubscription;
import com.workflowplatform.core.notification.domain.valueobject.*;
import com.workflowplatform.core.notification.infrastructure.persistence.entity.WebhookSubscriptionJpaEntity;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class WebhookSubscriptionJpaMapper {
  public WebhookSubscriptionJpaEntity toEntity(WebhookSubscription d) {
    var e = new WebhookSubscriptionJpaEntity();
    e.id = d.id().value();
    e.environmentId = d.environmentId();
    e.targetUrl = d.targetUrl().value();
    e.eventTypesJson =
        String.join(",", d.eventTypes().stream().map(WebhookEventType::value).toList());
    e.description = d.description();
    e.scopeProcessDefinitionId = d.scopeProcessDefinitionId();
    e.secretEncrypted = d.secret().encryptedValue();
    e.active = d.active();
    e.createdBy = d.createdBy();
    e.createdAt = d.createdAt();
    e.updatedAt = d.updatedAt();
    return e;
  }

  public WebhookSubscription toDomain(WebhookSubscriptionJpaEntity e) {
    List<WebhookEventType> events =
        e.eventTypesJson == null || e.eventTypesJson.isBlank()
            ? List.of()
            : Arrays.stream(e.eventTypesJson.split(",")).map(WebhookEventType::of).toList();
    return new WebhookSubscription(
        WebhookSubscriptionId.of(e.id),
        e.environmentId,
        WebhookTargetUrl.of(e.targetUrl),
        events,
        e.description,
        e.scopeProcessDefinitionId,
        WebhookSecret.encrypted(e.secretEncrypted),
        Boolean.TRUE.equals(e.active),
        e.createdBy,
        e.createdAt,
        e.updatedAt);
  }
}
