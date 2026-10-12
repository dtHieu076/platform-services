package com.workflowplatform.core.auditlog.entity;

import com.workflowplatform.core.auditlog.entity.enums.AuditActorType;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Domain entity của AuditLog — append-only, immutable về mặt nghiệp vụ (BR-004).
 *
 * <p>Không có business method mutate state. Chỉ có factory {@code createNew}. Ghi vào DB một lần,
 * không UPDATE, không DELETE.
 */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
public class AuditLogEntity {

  private static final int ACTION_MAX_LENGTH = 255;
  private static final int RESOURCE_TYPE_MAX_LENGTH = 100;
  private static final int RESOURCE_ID_MAX_LENGTH = 255;
  private static final int RESOURCE_NAME_MAX_LENGTH = 255;

  @Id private UUID id;

  @Column(name = "environment_id")
  private UUID environmentId;

  @Column(name = "actor_type", nullable = false, length = 50)
  private String actorType;

  @Column(name = "actor_user_id")
  private UUID actorUserId;

  @Column(name = "actor_service_id")
  private UUID actorServiceId;

  @Column(name = "action", nullable = false, length = 255)
  private String action;

  @Column(name = "resource_type", nullable = false, length = 100)
  private String resourceType;

  @Column(name = "resource_id", nullable = false, length = 255)
  private String resourceId;

  @Column(name = "resource_name", length = 255)
  private String resourceName;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "before_state", columnDefinition = "jsonb")
  private String beforeState;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "after_state", columnDefinition = "jsonb")
  private String afterState;

  @Column(name = "reason", columnDefinition = "text")
  private String reason;

  @Column(name = "ip_address", length = 45)
  private String ipAddress;

  @Column(name = "user_agent", columnDefinition = "text")
  private String userAgent;

  @Column(name = "request_id", length = 255)
  private String requestId;

  /** Set explicitly từ ClockPort — không dùng @CreationTimestamp để giữ behavior cũ. */
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static AuditLogEntity createNew(
      UUID environmentId,
      AuditActorType actorType,
      UUID actorUserId,
      UUID actorServiceId,
      String action,
      String resourceType,
      String resourceId,
      String resourceName,
      String beforeStateJson,
      String afterStateJson,
      String reason,
      String ipAddress,
      String userAgent,
      String requestId,
      Instant now) {

    Objects.requireNonNull(actorType, "actorType must not be null");
    Objects.requireNonNull(now, "createdAt must not be null");

    AuditLogEntity entity = new AuditLogEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setActorType(validateActorType(actorType, actorUserId, actorServiceId));
    entity.setActorUserId(actorUserId);
    entity.setActorServiceId(actorServiceId);
    entity.setAction(normalizeAction(action));
    entity.setResourceType(normalizeResourceType(resourceType));
    entity.setResourceId(normalizeResourceId(resourceId));
    entity.setResourceName(normalizeNullable(resourceName));
    entity.setBeforeState(normalizeJson(beforeStateJson));
    entity.setAfterState(normalizeJson(afterStateJson));
    entity.setReason(normalizeNullable(reason));
    entity.setIpAddress(normalizeNullable(ipAddress));
    entity.setUserAgent(normalizeNullable(userAgent));
    entity.setRequestId(normalizeNullable(requestId));
    entity.setCreatedAt(now);
    return entity;
  }

  // ============================================================
  // VALIDATION
  // ============================================================

  private static String validateActorType(
      AuditActorType actorType, UUID actorUserId, UUID actorServiceId) {

    switch (actorType) {
      case USER -> {
        Objects.requireNonNull(actorUserId, "actorUserId is required for USER actor");
        return AuditActorType.USER.dbValue();
      }
      case SERVICE -> {
        Objects.requireNonNull(actorServiceId, "actorServiceId is required for SERVICE actor");
        return AuditActorType.SERVICE.dbValue();
      }
      case SYSTEM -> {
        return AuditActorType.SYSTEM.dbValue();
      }
    }
    return actorType.dbValue();
  }

  private static String normalizeAction(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "AUDIT_ACTION_REQUIRED");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (normalized.length() > ACTION_MAX_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Audit action must not exceed " + ACTION_MAX_LENGTH + " characters");
    }
    return normalized;
  }

  private static String normalizeResourceType(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "RESOURCE_TYPE_REQUIRED");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (normalized.length() > RESOURCE_TYPE_MAX_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Resource type must not exceed " + RESOURCE_TYPE_MAX_LENGTH + " characters");
    }
    return normalized;
  }

  private static String normalizeResourceId(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "RESOURCE_ID_REQUIRED");
    }
    String normalized = value.trim();
    if (normalized.length() > RESOURCE_ID_MAX_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Resource id must not exceed " + RESOURCE_ID_MAX_LENGTH + " characters");
    }
    return normalized;
  }

  private static String normalizeNullable(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    String normalized = value.trim();
    return normalized.isEmpty() ? null : normalized;
  }

  private static String normalizeJson(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
