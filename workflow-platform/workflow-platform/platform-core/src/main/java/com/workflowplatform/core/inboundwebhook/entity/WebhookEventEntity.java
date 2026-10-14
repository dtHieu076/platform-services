package com.workflowplatform.core.inboundwebhook.entity;

import com.workflowplatform.core.inboundwebhook.entity.enums.WebhookEventStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Nhật ký một request webhook đến. Bất biến với các field "input" (received_at, raw_body, headers,
 * signature_value) — chỉ các field "output" mới được mutate một lần duy nhất qua business method.
 */
@Entity
@Table(name = "webhook_events")
@Getter
@Setter
@NoArgsConstructor
public class WebhookEventEntity {

  private static final int ERROR_MESSAGE_MAX = 4000;
  private static final int SIGNATURE_VALUE_MAX = 512;
  private static final int DEDUP_KEY_MAX = 255;

  @Id private UUID id;

  @Column(name = "endpoint_id", nullable = false)
  private UUID endpointId;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "received_at", nullable = false, updatable = false)
  private Instant receivedAt;

  @Column(name = "http_method", nullable = false, length = 10)
  private String httpMethod;

  @Column(name = "source_ip", length = 45)
  private String sourceIp;

  @Column(name = "user_agent", columnDefinition = "TEXT")
  private String userAgent;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "headers_json", columnDefinition = "jsonb")
  private Map<String, Object> headers;

  @Column(name = "raw_body", columnDefinition = "TEXT")
  private String rawBody;

  @Column(name = "body_size_bytes")
  private Integer bodySizeBytes;

  @Column(name = "signature_valid")
  private Boolean signatureValid;

  @Column(name = "signature_value", length = SIGNATURE_VALUE_MAX)
  private String signatureValue;

  @Column(name = "status", nullable = false, length = 32)
  private String status;

  @Column(name = "http_response_code")
  private Integer httpResponseCode;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "mapped_variables", columnDefinition = "jsonb")
  private Map<String, Object> mappedVariables;

  @Column(name = "triggered_instance_id")
  private UUID triggeredInstanceId;

  @Column(name = "triggered_at")
  private Instant triggeredAt;

  @Column(name = "processing_duration_ms")
  private Integer processingDurationMs;

  @Column(name = "dedup_key", length = DEDUP_KEY_MAX)
  private String dedupKey;

  // ============================================================
  // FACTORY
  // ============================================================

  public static WebhookEventEntity createReceived(
      UUID endpointId,
      UUID environmentId,
      String httpMethod,
      String sourceIp,
      String userAgent,
      Map<String, Object> headers,
      String rawBody,
      Integer bodySizeBytes,
      String signatureValue,
      String dedupKey,
      Instant receivedAt) {

    Objects.requireNonNull(endpointId, "endpointId");
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(httpMethod, "httpMethod");
    Objects.requireNonNull(receivedAt, "receivedAt");

    WebhookEventEntity entity = new WebhookEventEntity();
    entity.setId(UUID.randomUUID());
    entity.setEndpointId(endpointId);
    entity.setEnvironmentId(environmentId);
    entity.setReceivedAt(receivedAt);
    entity.setHttpMethod(truncate(httpMethod.trim().toUpperCase(), 10));
    entity.setSourceIp(truncate(sourceIp, 45));
    entity.setUserAgent(userAgent);
    entity.setHeaders(headers == null ? Map.of() : Map.copyOf(headers));
    entity.setRawBody(rawBody);
    entity.setBodySizeBytes(bodySizeBytes);
    entity.setSignatureValue(truncate(signatureValue, SIGNATURE_VALUE_MAX));
    entity.setStatus(WebhookEventStatus.RECEIVED.dbValue());
    entity.setDedupKey(truncate(dedupKey, DEDUP_KEY_MAX));
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void markSignatureVerified(boolean valid) {
    this.signatureValid = valid;
  }

  public void markProcessed(
      Map<String, Object> mappedVariables,
      UUID triggeredInstanceId,
      int httpResponseCode,
      int durationMs,
      Instant triggeredAt) {

    this.status = WebhookEventStatus.PROCESSED.dbValue();
    this.mappedVariables = mappedVariables == null ? Map.of() : Map.copyOf(mappedVariables);
    this.triggeredInstanceId = triggeredInstanceId;
    this.httpResponseCode = httpResponseCode;
    this.processingDurationMs = durationMs;
    this.triggeredAt = triggeredAt;
    this.errorMessage = null;
  }

  public void markDuplicated(int httpResponseCode, int durationMs) {
    this.status = WebhookEventStatus.DUPLICATED.dbValue();
    this.httpResponseCode = httpResponseCode;
    this.processingDurationMs = durationMs;
  }

  public void markRejectedSignature(int httpResponseCode, int durationMs) {
    this.status = WebhookEventStatus.REJECTED_SIGNATURE.dbValue();
    this.signatureValid = false;
    this.httpResponseCode = httpResponseCode;
    this.processingDurationMs = durationMs;
  }

  public void markRejectedIp(int httpResponseCode, int durationMs) {
    this.status = WebhookEventStatus.REJECTED_IP.dbValue();
    this.httpResponseCode = httpResponseCode;
    this.processingDurationMs = durationMs;
  }

  public void markRejectedRateLimit(int httpResponseCode, int durationMs) {
    this.status = WebhookEventStatus.REJECTED_RATE_LIMIT.dbValue();
    this.httpResponseCode = httpResponseCode;
    this.processingDurationMs = durationMs;
  }

  public void markProcessingFailed(String errorMessage, int httpResponseCode, int durationMs) {
    this.status = WebhookEventStatus.PROCESSING_FAILED.dbValue();
    this.errorMessage = truncate(errorMessage, ERROR_MESSAGE_MAX);
    this.httpResponseCode = httpResponseCode;
    this.processingDurationMs = durationMs;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public WebhookEventStatus statusEnum() {
    return WebhookEventStatus.from(this.status);
  }

  public boolean isTerminal() {
    return statusEnum().isTerminal();
  }

  // ============================================================
  // INTERNAL
  // ============================================================

  private static String truncate(String value, int max) {
    if (value == null) return null;
    return value.length() > max ? value.substring(0, max) : value;
  }
}
