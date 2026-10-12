package com.workflowplatform.core.notification.entity;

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
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "alert_notifications")
@Getter
@Setter
@NoArgsConstructor
public class AlertNotificationEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "alert_rule_id", nullable = false)
  private UUID alertRuleId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload_json", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> payload;

  @CreationTimestamp
  @Column(name = "triggered_at", nullable = false, updatable = false)
  private Instant triggeredAt;

  public static AlertNotificationEntity create(
      UUID environmentId, UUID alertRuleId, Map<String, Object> payload) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(alertRuleId, "alertRuleId");

    AlertNotificationEntity entity = new AlertNotificationEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setAlertRuleId(alertRuleId);
    entity.setPayload(payload == null ? Map.of() : Map.copyOf(payload));
    return entity;
  }
}
