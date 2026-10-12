package com.workflowplatform.core.notification.entity;

import com.workflowplatform.core.notification.entity.enums.NotificationChannelType;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "notification_channels")
@Getter
@Setter
@NoArgsConstructor
public class NotificationChannelEntity {

  private static final int NAME_MAX = 255;

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "name", nullable = false, length = 255)
  private String name;

  @Column(name = "type", nullable = false, length = 50)
  private String type;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "config", columnDefinition = "jsonb")
  private Map<String, Object> config;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "created_by")
  private UUID createdBy;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static NotificationChannelEntity create(
      UUID environmentId,
      String name,
      String type,
      Map<String, Object> config,
      UUID createdBy,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(now, "now");

    NotificationChannelEntity entity = new NotificationChannelEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setName(validateName(name));
    entity.setType(NotificationChannelType.from(type).dbValue());
    entity.setConfig(config == null ? Map.of() : Map.copyOf(config));
    entity.setEnabled(true);
    entity.setCreatedBy(createdBy);
    return entity;
  }

  // ============================================================
  // VALIDATION
  // ============================================================

  private static String validateName(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Channel name is required");
    }
    String normalized = value.trim();
    if (normalized.length() > NAME_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Channel name must not exceed " + NAME_MAX);
    }
    return normalized;
  }
}
