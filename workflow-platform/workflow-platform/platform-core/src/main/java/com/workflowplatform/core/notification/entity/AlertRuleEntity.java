package com.workflowplatform.core.notification.entity;

import com.workflowplatform.core.notification.entity.enums.AlertComparisonOperator;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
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
@Table(name = "alert_rules")
@Getter
@Setter
@NoArgsConstructor
public class AlertRuleEntity {

  private static final int NAME_MAX = 255;
  private static final int METRIC_MAX = 100;

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "name", nullable = false, length = 255)
  private String name;

  @Column(name = "metric_type", nullable = false, length = 100)
  private String metricType;

  @Column(name = "comparison_operator", nullable = false, length = 50)
  private String comparisonOperator;

  @Column(name = "threshold_value", nullable = false, precision = 18, scale = 4)
  private BigDecimal thresholdValue;

  @Column(name = "window_minutes", nullable = false)
  private Integer windowMinutes;

  @Column(name = "owner_team_id")
  private UUID ownerTeamId;

  @Column(name = "notification_channel_id")
  private UUID notificationChannelId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "extra_filters", columnDefinition = "jsonb")
  private Map<String, Object> extraFilters;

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

  public static AlertRuleEntity create(
      UUID id,
      UUID environmentId,
      String name,
      String metricType,
      String comparisonOperator,
      BigDecimal thresholdValue,
      Integer windowMinutes,
      UUID ownerTeamId,
      UUID notificationChannelId,
      Map<String, Object> extraFilters,
      boolean enabled,
      UUID createdBy,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(thresholdValue, "thresholdValue");
    Objects.requireNonNull(now, "now");

    AlertRuleEntity entity = new AlertRuleEntity();
    entity.setId(id == null ? UUID.randomUUID() : id);
    entity.setEnvironmentId(environmentId);
    entity.setName(validateName(name));
    entity.setMetricType(validateMetric(metricType));
    entity.setComparisonOperator(AlertComparisonOperator.from(comparisonOperator).dbValue());
    entity.setThresholdValue(thresholdValue);
    entity.setWindowMinutes(validateWindow(windowMinutes));
    entity.setOwnerTeamId(ownerTeamId);
    entity.setNotificationChannelId(notificationChannelId);
    entity.setExtraFilters(extraFilters == null ? Map.of() : Map.copyOf(extraFilters));
    entity.setEnabled(enabled);
    entity.setCreatedBy(createdBy);
    return entity;
  }

  // ============================================================
  // VALIDATION HELPERS
  // ============================================================

  private static String validateName(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Alert rule name is required");
    }
    String normalized = value.trim();
    if (normalized.length() > NAME_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Alert rule name must not exceed " + NAME_MAX);
    }
    return normalized;
  }

  private static String validateMetric(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Metric type is required");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (normalized.length() > METRIC_MAX) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Metric type must not exceed " + METRIC_MAX);
    }
    return normalized;
  }

  private static Integer validateWindow(Integer value) {
    if (value == null || value <= 0) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Window minutes must be positive");
    }
    return value;
  }
}
