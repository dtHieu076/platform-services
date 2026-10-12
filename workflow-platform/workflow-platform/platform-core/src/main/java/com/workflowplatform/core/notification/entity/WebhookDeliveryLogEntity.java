package com.workflowplatform.core.notification.entity;

import com.workflowplatform.core.notification.entity.enums.WebhookDeliveryStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "webhook_delivery_logs")
@Getter
@Setter
@NoArgsConstructor
public class WebhookDeliveryLogEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "webhook_subscription_id", nullable = false)
  private UUID webhookSubscriptionId;

  @Column(name = "event_type", nullable = false, length = 100)
  private String eventType;

  @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
  private String payloadJson;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @Column(name = "attempt_count", nullable = false)
  private Integer attemptCount;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @CreationTimestamp
  @Column(name = "delivered_at", nullable = false, updatable = false)
  private Instant deliveredAt;

  public static WebhookDeliveryLogEntity create(
      UUID environmentId,
      UUID webhookSubscriptionId,
      String eventType,
      String payloadJson,
      boolean success,
      String errorMessage) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(webhookSubscriptionId, "webhookSubscriptionId");

    WebhookDeliveryLogEntity entity = new WebhookDeliveryLogEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setWebhookSubscriptionId(webhookSubscriptionId);
    entity.setEventType(eventType);
    entity.setPayloadJson(payloadJson == null ? "{}" : payloadJson);
    entity.setStatus(
        (success ? WebhookDeliveryStatus.SUCCEEDED : WebhookDeliveryStatus.FAILED).name());
    entity.setAttemptCount(1);
    entity.setErrorMessage(errorMessage);
    return entity;
  }
}
