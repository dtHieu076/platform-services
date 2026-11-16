package com.workflowplatform.core.outboundwebhook.entity;

import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookStatus;
import jakarta.persistence.*;
import java.net.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(name = "outbound_webhook_endpoints")
@Getter
@NoArgsConstructor
public class OutboundWebhookEndpointEntity {
  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(nullable = false, length = 255)
  private String name;

  @Column(columnDefinition = "text")
  private String description;

  @Column(name = "target_url", nullable = false, columnDefinition = "text")
  private String targetUrl;

  @Column(name = "secret_encrypted", nullable = false, columnDefinition = "text")
  private String secretEncrypted;

  @Column(name = "secret_prefix", nullable = false, length = 32)
  private String secretPrefix;

  @Column(name = "previous_secret_encrypted", columnDefinition = "text")
  private String previousSecretEncrypted;

  @Column(name = "previous_secret_expires_at")
  private Instant previousSecretExpiresAt;

  @Column(name = "owner_team_id", nullable = false)
  private UUID ownerTeamId;

  @Column(name = "rate_limit_per_second", nullable = false)
  private int rateLimitPerSecond;

  @Column(name = "timeout_ms", nullable = false)
  private int timeoutMs;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private OutboundWebhookStatus status;

  @Column(name = "consecutive_failures", nullable = false)
  private int consecutiveFailures;

  @Column(name = "last_success_at")
  private Instant lastSuccessAt;

  @Column(name = "last_failure_at")
  private Instant lastFailureAt;

  @Column(name = "last_failure_reason", columnDefinition = "text")
  private String lastFailureReason;

  @Column(name = "created_by", nullable = false)
  private UUID createdBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "paused_at")
  private Instant pausedAt;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  public static OutboundWebhookEndpointEntity create(
      UUID env,
      String name,
      String desc,
      String url,
      String encrypted,
      String prefix,
      UUID owner,
      int rate,
      int timeout,
      UUID actor,
      Instant now) {
    var e = new OutboundWebhookEndpointEntity();
    e.id = UUID.randomUUID();
    e.environmentId = Objects.requireNonNull(env);
    e.name = validName(name);
    e.description = normalize(desc, 2000);
    e.targetUrl = validUrl(url);
    e.secretEncrypted = required(encrypted);
    e.secretPrefix = required(prefix);
    e.ownerTeamId = Objects.requireNonNull(owner);
    e.rateLimitPerSecond = range(rate, 1, 1000, "rateLimitPerSecond");
    e.timeoutMs = range(timeout, 1000, 60000, "timeoutMs");
    e.status = OutboundWebhookStatus.ACTIVE;
    e.createdBy = Objects.requireNonNull(actor);
    e.createdAt = now;
    e.updatedAt = now;
    return e;
  }

  public void update(
      String name, String desc, String url, UUID owner, int rate, int timeout, Instant now) {
    requireUsable();
    boolean changed = !targetUrl.equals(url.trim());
    this.name = validName(name);
    this.description = normalize(desc, 2000);
    this.targetUrl = validUrl(url);
    this.ownerTeamId = Objects.requireNonNull(owner);
    this.rateLimitPerSecond = range(rate, 1, 1000, "rateLimitPerSecond");
    this.timeoutMs = range(timeout, 1000, 60000, "timeoutMs");
    if (changed) {
      consecutiveFailures = 0;
      lastFailureReason = null;
    }
    updatedAt = now;
  }

  public void pause(Instant now) {
    requireUsable();
    status = OutboundWebhookStatus.PAUSED;
    pausedAt = now;
    updatedAt = now;
  }

  public void activate(Instant now) {
    requireUsable();
    status = OutboundWebhookStatus.ACTIVE;
    pausedAt = null;
    consecutiveFailures = 0;
    lastFailureReason = null;
    updatedAt = now;
  }

  public void autoPause(String reason, Instant now) {
    requireUsable();
    status = OutboundWebhookStatus.AUTO_PAUSED;
    pausedAt = now;
    lastFailureReason = truncate(reason, 4000);
    updatedAt = now;
  }

  public void delete(Instant now) {
    if (deletedAt != null) return;
    status = OutboundWebhookStatus.DELETED;
    deletedAt = now;
    updatedAt = now;
  }

  public void rotateSecret(
      String encrypted, String prefix, Instant previousExpiresAt, Instant now) {
    requireUsable();
    previousSecretEncrypted = secretEncrypted;
    previousSecretExpiresAt = previousExpiresAt;
    secretEncrypted = required(encrypted);
    secretPrefix = required(prefix);
    consecutiveFailures = 0;
    lastFailureReason = null;
    updatedAt = now;
  }

  public void revokePreviousSecret(Instant now) {
    previousSecretEncrypted = null;
    previousSecretExpiresAt = null;
    updatedAt = now;
  }

  public void recordSuccess(Instant now) {
    consecutiveFailures = 0;
    lastSuccessAt = now;
    lastFailureReason = null;
    updatedAt = now;
  }

  public void recordFailure(String reason, Instant now) {
    consecutiveFailures++;
    lastFailureAt = now;
    lastFailureReason = truncate(reason, 4000);
    updatedAt = now;
  }

  public boolean shouldAutoPause(int threshold, Duration noSuccess, Instant now) {
    return status == OutboundWebhookStatus.ACTIVE
        && (consecutiveFailures >= threshold
            || (lastFailureAt != null
                && lastFailureAt.isAfter(now.minus(noSuccess))
                && (lastSuccessAt == null || lastSuccessAt.isBefore(now.minus(noSuccess)))));
  }

  public boolean isDeliverable() {
    return deletedAt == null && status.deliverable();
  }

  private void requireUsable() {
    if (deletedAt != null) throw new IllegalStateException("OUTBOUND_WEBHOOK_ENDPOINT_DELETED");
  }

  private static String validName(String v) {
    String n = normalize(v, 255);
    if (n == null) throw new IllegalArgumentException("OUTBOUND_WEBHOOK_NAME_REQUIRED");
    return n;
  }

  private static String validUrl(String v) {
    try {
      URI u = new URI(required(v));
      if (!Set.of("http", "https").contains(u.getScheme()) || u.getHost() == null)
        throw new IllegalArgumentException();
      return u.toString();
    } catch (Exception e) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_URL_INVALID");
    }
  }

  private static String normalize(String v, int max) {
    if (v == null || v.isBlank()) return null;
    String n = v.trim().replaceAll("\\s+", " ");
    if (n.length() > max) throw new IllegalArgumentException("VALUE_TOO_LONG");
    return n;
  }

  private static String required(String v) {
    if (v == null || v.isBlank()) throw new IllegalArgumentException("VALUE_REQUIRED");
    return v.trim();
  }

  private static int range(int v, int min, int max, String f) {
    if (v < min || v > max) throw new IllegalArgumentException(f + "_OUT_OF_RANGE");
    return v;
  }

  private static String truncate(String v, int n) {
    return v == null ? null : v.substring(0, Math.min(n, v.length()));
  }
}
