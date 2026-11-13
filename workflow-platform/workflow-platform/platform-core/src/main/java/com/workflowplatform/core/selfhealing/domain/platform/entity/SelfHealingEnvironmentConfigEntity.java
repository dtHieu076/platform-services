package com.workflowplatform.core.selfhealing.domain.platform.entity;

import com.workflowplatform.core.selfhealing.domain.agent.enums.AutonomyLevel;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "selfhealing_environment_configs")
@Getter
@Setter
@NoArgsConstructor
public class SelfHealingEnvironmentConfigEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false, unique = true)
  private UUID environmentId;

  @Column(name = "auto_approve_min_confidence", nullable = false, precision = 4, scale = 3)
  private BigDecimal autoApproveMinConfidence;

  @Column(name = "auto_approve_max_blast_radius", nullable = false)
  private int autoApproveMaxBlastRadius;

  @Column(name = "max_attempts_per_failure", nullable = false)
  private int maxAttemptsPerFailure;

  @Column(name = "verification_window_seconds", nullable = false)
  private int verificationWindowSeconds;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "allowed_actions", nullable = false, columnDefinition = "jsonb")
  private List<String> allowedActions;

  @Column(name = "redaction_enabled", nullable = false)
  private boolean redactionEnabled;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "redaction_rules", nullable = false, columnDefinition = "jsonb")
  private List<Map<String, Object>> redactionRules;

  @Column(name = "selfhealing_enabled", nullable = false)
  private boolean selfhealingEnabled;

  @Column(name = "ai_enabled", nullable = false)
  private boolean aiEnabled;

  @Column(name = "max_calls_per_minute", nullable = false)
  private int maxCallsPerMinute;

  @Column(name = "max_calls_per_day", nullable = false)
  private int maxCallsPerDay;

  @Column(name = "autonomy_level", nullable = false)
  private int autonomyLevel;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "registered_webhooks", nullable = false, columnDefinition = "jsonb")
  private List<Map<String, Object>> registeredWebhooks;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "performance_alert_config", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> performanceAlertConfig;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static SelfHealingEnvironmentConfigEntity defaultFor(UUID environmentId, Instant now) {
    SelfHealingEnvironmentConfigEntity e = new SelfHealingEnvironmentConfigEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(environmentId);
    e.setAutoApproveMinConfidence(new BigDecimal("0.800"));
    e.setAutoApproveMaxBlastRadius(5);
    e.setMaxAttemptsPerFailure(3);
    e.setVerificationWindowSeconds(120);
    e.setAllowedActions(List.of("retry_incident", "update_variable", "terminate_instance"));
    e.setRedactionEnabled(true);
    e.setRedactionRules(List.of());
    e.setSelfhealingEnabled(true);
    e.setAiEnabled(true);
    e.setMaxCallsPerMinute(20);
    e.setMaxCallsPerDay(1000);
    e.setAutonomyLevel(1);
    e.setRegisteredWebhooks(List.of());
    e.setPerformanceAlertConfig(
        Map.of(
            "enabled", true, "channels", List.of(), "webhookIds", List.of(), "minSeverity", "NEW"));
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public AutonomyLevel getAutonomy() {
    return switch (Math.max(0, Math.min(2, this.autonomyLevel))) {
      case 0 -> AutonomyLevel.L0;
      case 1 -> AutonomyLevel.L1;
      default -> AutonomyLevel.L2;
    };
  }

  public void touch(Instant now) {
    this.updatedAt = now;
  }
}
