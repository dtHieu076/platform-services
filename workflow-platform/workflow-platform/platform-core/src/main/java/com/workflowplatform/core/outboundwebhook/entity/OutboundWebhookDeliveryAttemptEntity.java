package com.workflowplatform.core.outboundwebhook.entity;

import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient.DeliveryResult;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookFailureClass;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "outbound_webhook_delivery_attempts")
@Getter
@NoArgsConstructor
public class OutboundWebhookDeliveryAttemptEntity {

  @Id private UUID id;

  @Column(name = "event_id", nullable = false)
  private UUID eventId;

  @Column(name = "subscription_id", nullable = false)
  private UUID subscriptionId;

  @Column(name = "endpoint_id", nullable = false)
  private UUID endpointId;

  @Column(name = "attempt_number", nullable = false)
  private int attemptNumber;

  @Column(name = "target_url", nullable = false, columnDefinition = "text")
  private String targetUrl;

  @Column(name = "http_status")
  private Integer httpStatus;

  @Column(name = "latency_ms", nullable = false)
  private long latencyMs;

  @Column(name = "response_body_preview", columnDefinition = "text")
  private String responseBodyPreview;

  @Column(name = "error_message", columnDefinition = "text")
  private String errorMessage;

  @Enumerated(EnumType.STRING)
  @Column(name = "failure_class", length = 30)
  private OutboundWebhookFailureClass failureClass;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  public static OutboundWebhookDeliveryAttemptEntity create(
      OutboundWebhookEventEntity event, DeliveryResult result, Instant occurredAt) {
    OutboundWebhookDeliveryAttemptEntity attempt = new OutboundWebhookDeliveryAttemptEntity();

    attempt.id = UUID.randomUUID();
    attempt.eventId = event.getId();
    attempt.subscriptionId = event.getSubscriptionId();
    attempt.endpointId = event.getEndpointId();
    attempt.attemptNumber = event.getAttemptCount() + 1;
    attempt.targetUrl = event.getEndpointUrlSnapshot();
    attempt.httpStatus = result.httpStatus();
    attempt.latencyMs = result.latencyMs();
    attempt.responseBodyPreview = truncate(result.responseBodyPreview(), 2_000);
    attempt.errorMessage = truncate(result.errorMessage(), 4_000);
    attempt.failureClass = result.failureClass();
    attempt.occurredAt = occurredAt;

    return attempt;
  }

  public boolean isSuccessful() {
    return httpStatus != null && httpStatus >= 200 && httpStatus < 300;
  }

  private static String truncate(String value, int maxLength) {
    if (value == null) {
      return null;
    }

    return value.substring(0, Math.min(value.length(), maxLength));
  }
}
