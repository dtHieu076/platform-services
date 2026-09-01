package com.workflowplatform.core.notification.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhook_delivery_logs")
public class WebhookDeliveryLogJpaEntity {
    @Id public UUID id;
    public UUID environmentId;
    public UUID webhookSubscriptionId;
    public String eventType;
    public String payloadJson;
    public String status;
    public Integer attemptCount;
    public String errorMessage;
    public Instant deliveredAt;
}
