package com.workflowplatform.core.worker.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain entity đại diện cho một Worker đã đăng ký.
 *
 * <p>Immutable — repository tạo instance mới khi cần update. Không phải JPA entity — state lưu
 * trong ConcurrentHashMap (single-node) hoặc Redis (multi-node).
 */
public record Worker(
    String workerId,
    UUID serviceId,
    UUID environmentId,
    String serviceName,
    List<String> grantedTopics,
    Integer maxJobs,
    Long jobTimeoutMs,
    Instant registeredAt,
    Map<String, Object> metadata,
    Instant lastHeartbeat,
    Instant disconnectedAt) {

  private static final int WORKER_ID_MAX_LENGTH = 512;
  private static final int SERVICE_NAME_MAX_LENGTH = 255;

  public Worker {
    Objects.requireNonNull(workerId, "workerId");
    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(registeredAt, "registeredAt");
    Objects.requireNonNull(lastHeartbeat, "lastHeartbeat");

    workerId = workerId.trim();
    if (workerId.isEmpty()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "WORKER_ID_REQUIRED");
    }
    if (workerId.length() > WORKER_ID_MAX_LENGTH) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "WORKER_ID_TOO_LONG");
    }

    serviceName = normalizeNullable(serviceName);
    if (serviceName != null && serviceName.length() > SERVICE_NAME_MAX_LENGTH) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SERVICE_NAME_TOO_LONG");
    }

    grantedTopics =
        grantedTopics == null
            ? List.of()
            : grantedTopics.stream()
                .filter(t -> t != null && !t.isBlank())
                .map(String::trim)
                .distinct()
                .toList();

    metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Coi worker là "live" nếu chưa disconnect. */
  public boolean isLive() {
    return disconnectedAt == null;
  }

  /** Đánh dấu worker đã disconnect — immutable, trả instance mới. */
  public Worker markDisconnected(Instant at) {
    if (disconnectedAt != null) {
      return this; // idempotent
    }
    return new Worker(
        workerId,
        serviceId,
        environmentId,
        serviceName,
        grantedTopics,
        maxJobs,
        jobTimeoutMs,
        registeredAt,
        metadata,
        lastHeartbeat,
        at);
  }

  /** Kiểm tra topic có được cấp không. Null/blank → true (giữ behavior cũ). */
  public boolean hasTopic(String topic) {
    if (topic == null || topic.isBlank()) {
      return true;
    }
    String normalized = topic.trim();
    return grantedTopics.stream().anyMatch(t -> t.equalsIgnoreCase(normalized));
  }

  /** Cập nhật heartbeat — immutable, trả instance mới. */
  public Worker heartbeatAt(Instant at) {
    return new Worker(
        workerId,
        serviceId,
        environmentId,
        serviceName,
        grantedTopics,
        maxJobs,
        jobTimeoutMs,
        registeredAt,
        metadata,
        at,
        disconnectedAt);
  }

  public Worker mergeMetadata(Map<String, Object> nextMetadata) {
    if (nextMetadata == null || nextMetadata.isEmpty()) return this;
    Map<String, Object> merged = new LinkedHashMap<>(metadata);
    merged.putAll(nextMetadata);
    return new Worker(
        workerId,
        serviceId,
        environmentId,
        serviceName,
        grantedTopics,
        maxJobs,
        jobTimeoutMs,
        registeredAt,
        Map.copyOf(merged),
        lastHeartbeat,
        disconnectedAt);
  }

  /** Kiểm tra lease có hết hạn không. */
  public boolean isLeaseExpired(Instant now, Duration leaseTtl) {
    if (now == null || leaseTtl == null) {
      return false;
    }
    Instant expiresAt = lastHeartbeat.plus(leaseTtl);
    return !expiresAt.isAfter(now);
  }

  // ============================================================
  // INTERNAL
  // ============================================================

  private static String normalizeNullable(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
