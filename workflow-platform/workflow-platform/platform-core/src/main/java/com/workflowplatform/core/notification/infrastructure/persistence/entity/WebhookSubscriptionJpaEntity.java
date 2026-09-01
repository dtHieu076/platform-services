package com.workflowplatform.core.notification.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhook_subscriptions")
public class WebhookSubscriptionJpaEntity {
    @Id public UUID id;
    public UUID environmentId;
    public String targetUrl;
    public String eventTypesJson;
    public String description;
    public UUID scopeProcessDefinitionId;
    public String secretEncrypted;
    public Boolean active;
    public UUID createdBy;
    public Instant createdAt;
    public Instant updatedAt;
}
