package com.workflowplatform.core.outboundwebhook.entity;

import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient.DeliveryResult;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookSubscriptionEntity.DeliveryPolicy;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookSubscriptionEntity.RetryDecision;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookEventStatus;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookFailureClass;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbound_webhook_events")
@Getter
@NoArgsConstructor
public class OutboundWebhookEventEntity {

  @Id private UUID id;

  @Column(name = "source_event_id", nullable = false)
  private UUID sourceEventId;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "subscription_id", nullable = false)
  private UUID subscriptionId;

  @Column(name = "endpoint_id", nullable = false)
  private UUID endpointId;

  @Column(name = "event_type", nullable = false, length = 150)
  private String eventType;

  @Column(name = "schema_version", nullable = false, length = 30)
  private String schemaVersion;

  @Column(name = "aggregate_id")
  private UUID aggregateId;

  @Column(name = "correlation_key", length = 255)
  private String correlationKey;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload_json", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> payloadJson;

  @Column(name = "endpoint_url_snapshot", nullable = false, columnDefinition = "text")
  private String endpointUrlSnapshot;

  @Column(name = "secret_encrypted_snapshot", nullable = false, columnDefinition = "text")
  private String secretEncryptedSnapshot;

  @Column(name = "timeout_ms_snapshot", nullable = false)
  private int timeoutMsSnapshot;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "delivery_policy_snapshot", nullable = false, columnDefinition = "jsonb")
  private DeliveryPolicy deliveryPolicySnapshot;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private OutboundWebhookEventStatus status;

  @Column(name = "attempt_count", nullable = false)
  private int attemptCount;

  @Column(name = "next_attempt_at")
  private Instant nextAttemptAt;

  @Column(nullable = false)
  private Instant deadline;

  @Enumerated(EnumType.STRING)
  @Column(name = "last_failure_class", length = 30)
  private OutboundWebhookFailureClass lastFailureClass;

  @Column(name = "last_failure_reason", columnDefinition = "text")
  private String lastFailureReason;

  @Column(name = "last_http_status")
  private Integer lastHttpStatus;

  @Column(name = "last_latency_ms")
  private Long lastLatencyMs;

  @Column(name = "lease_owner", length = 128)
  private String leaseOwner;

  @Column(name = "lease_until")
  private Instant leaseUntil;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "delivered_at")
  private Instant deliveredAt;

  public static OutboundWebhookEventEntity createPending(
      UUID sourceEventId,
      UUID environmentId,
      OutboundWebhookSubscriptionEntity subscription,
      OutboundWebhookEndpointEntity endpoint,
      String eventType,
      String schemaVersion,
      UUID aggregateId,
      String correlationKey,
      Map<String, Object> payload,
      Instant occurredAt,
      Instant now) {
    Objects.requireNonNull(sourceEventId);
    Objects.requireNonNull(environmentId);
    Objects.requireNonNull(subscription);
    Objects.requireNonNull(endpoint);
    Objects.requireNonNull(eventType);
    Objects.requireNonNull(occurredAt);
    Objects.requireNonNull(now);

    if (!endpoint.isDeliverable()) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_ENDPOINT_NOT_DELIVERABLE");
    }

    if (!subscription.isActiveAt(now)) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_SUBSCRIPTION_NOT_ACTIVE");
    }

    OutboundWebhookEventEntity event = new OutboundWebhookEventEntity();

    event.id = UUID.randomUUID();
    event.sourceEventId = sourceEventId;
    event.environmentId = environmentId;
    event.subscriptionId = subscription.getId();
    event.endpointId = endpoint.getId();
    event.eventType = eventType.trim();
    event.schemaVersion = normalizeSchemaVersion(schemaVersion);
    event.aggregateId = aggregateId;
    event.correlationKey = normalize(correlationKey, 255);
    event.payloadJson = payload == null ? Map.of() : Map.copyOf(payload);
    event.endpointUrlSnapshot = endpoint.getTargetUrl();
    event.secretEncryptedSnapshot = endpoint.getSecretEncrypted();
    event.timeoutMsSnapshot = endpoint.getTimeoutMs();
    event.deliveryPolicySnapshot = subscription.getDeliveryPolicy();
    event.occurredAt = occurredAt;
    event.status = OutboundWebhookEventStatus.PENDING;
    event.attemptCount = 0;
    event.nextAttemptAt = now;
    event.deadline = subscription.getDeliveryPolicy().calculateDeadline(occurredAt);
    event.createdAt = now;
    event.updatedAt = now;

    return event;
  }

  public boolean canBeClaimed(Instant now) {
    if (status != OutboundWebhookEventStatus.PENDING) {
      return false;
    }

    if (nextAttemptAt == null || nextAttemptAt.isAfter(now)) {
      return false;
    }

    return leaseUntil == null || !leaseUntil.isAfter(now);
  }

  public void claim(String workerId, Instant leaseUntil, Instant now) {
    if (!canBeClaimed(now)) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_EVENT_NOT_CLAIMABLE");
    }

    if (workerId == null || workerId.isBlank()) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_WORKER_ID_REQUIRED");
    }

    if (leaseUntil == null || !leaseUntil.isAfter(now)) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_LEASE_INVALID");
    }

    status = OutboundWebhookEventStatus.PROCESSING;
    leaseOwner = workerId;
    this.leaseUntil = leaseUntil;
    updatedAt = now;
  }

  public void releaseExpiredLease(Instant now) {
    if (status != OutboundWebhookEventStatus.PROCESSING) {
      return;
    }

    if (leaseUntil == null || leaseUntil.isAfter(now)) {
      return;
    }

    status = OutboundWebhookEventStatus.PENDING;
    nextAttemptAt = now;
    leaseOwner = null;
    leaseUntil = null;
    updatedAt = now;
  }

  public void completeSuccess(DeliveryResult result, Instant now) {
    requireProcessing();

    if (!result.success()) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_RESULT_NOT_SUCCESSFUL");
    }

    attemptCount++;
    status = OutboundWebhookEventStatus.DELIVERED;
    lastHttpStatus = result.httpStatus();
    lastLatencyMs = result.latencyMs();
    lastFailureClass = null;
    lastFailureReason = null;
    nextAttemptAt = null;
    deliveredAt = now;
    clearLease();
    updatedAt = now;
  }

  public void completeFailure(DeliveryResult result, RetryDecision decision, Instant now) {
    requireProcessing();

    if (result.success()) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_RESULT_NOT_FAILURE");
    }

    attemptCount++;
    lastHttpStatus = result.httpStatus();
    lastLatencyMs = result.latencyMs();
    lastFailureClass = result.failureClass();
    lastFailureReason = truncate(result.errorMessage(), 4_000);

    if (decision.retry()) {
      status = OutboundWebhookEventStatus.PENDING;
      nextAttemptAt = decision.nextAttemptAt();
    } else {
      status = OutboundWebhookEventStatus.DEAD_LETTER;
      nextAttemptAt = null;
      lastFailureReason = mergeReason(decision.reason(), lastFailureReason);
    }

    clearLease();
    updatedAt = now;
  }

  public void markDeadLetter(String reason, Instant now) {
    if (status == OutboundWebhookEventStatus.DELIVERED
        || status == OutboundWebhookEventStatus.DEAD_LETTER) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_EVENT_CANNOT_DEAD_LETTER");
    }

    status = OutboundWebhookEventStatus.DEAD_LETTER;
    nextAttemptAt = null;
    lastFailureReason = truncate(reason, 4_000);
    clearLease();
    updatedAt = now;
  }

  public void replay(Instant now) {
    if (status != OutboundWebhookEventStatus.DEAD_LETTER) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_EVENT_NOT_DEAD_LETTER");
    }

    status = OutboundWebhookEventStatus.PENDING;
    attemptCount = 0;
    nextAttemptAt = now;
    deadline = deliveryPolicySnapshot.calculateDeadline(now);
    lastFailureClass = null;
    lastFailureReason = null;
    lastHttpStatus = null;
    lastLatencyMs = null;
    deliveredAt = null;
    clearLease();
    updatedAt = now;
  }

  public boolean isExpired(Instant now) {
    return !now.isBefore(deadline);
  }

  public boolean isDeadLetter() {
    return status == OutboundWebhookEventStatus.DEAD_LETTER;
  }

  private void requireProcessing() {
    if (status != OutboundWebhookEventStatus.PROCESSING) {
      throw new IllegalStateException("OUTBOUND_WEBHOOK_EVENT_NOT_PROCESSING");
    }
  }

  private void clearLease() {
    leaseOwner = null;
    leaseUntil = null;
  }

  private static String normalizeSchemaVersion(String value) {
    if (value == null || value.isBlank()) {
      return "1.0";
    }

    return value.trim();
  }

  private static String normalize(String value, int maxLength) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalized = value.trim();

    if (normalized.length() > maxLength) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_VALUE_TOO_LONG");
    }

    return normalized;
  }

  private static String mergeReason(String decisionReason, String deliveryReason) {
    if (deliveryReason == null || deliveryReason.isBlank()) {
      return truncate(decisionReason, 4_000);
    }

    return truncate(decisionReason + ": " + deliveryReason, 4_000);
  }

  private static String truncate(String value, int maxLength) {
    if (value == null) {
      return null;
    }

    return value.substring(0, Math.min(value.length(), maxLength));
  }
}
