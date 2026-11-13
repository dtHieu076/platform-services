package com.workflowplatform.core.selfhealing.domain.platform.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.workflowplatform.core.selfhealing.domain.platform.enums.ChangeEventType;

@Entity
@Table(name = "change_events")
@Getter
@Setter
@NoArgsConstructor
public class ChangeEventEntity {

  @Id private UUID id;

  @Enumerated(EnumType.STRING)
  @Column(name = "event_type", nullable = false, length = 32)
  private ChangeEventType eventType;

  @Column(name = "target_id", nullable = false, length = 255)
  private String targetId;

  @Column(name = "target_type", nullable = false, length = 64)
  private String targetType;

  @Column(name = "changed_at", nullable = false)
  private Instant changedAt;

  @Column(name = "actor_id")
  private UUID actorId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "diff_summary_json", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> diffSummaryJson;

  @Column(name = "environment_id")
  private UUID environmentId;

  public static ChangeEventEntity create(
      ChangeEventType eventType,
      String targetId,
      String targetType,
      UUID actorId,
      Map<String, Object> diffSummary,
      Instant now) {
    Objects.requireNonNull(eventType, "eventType");
    Objects.requireNonNull(targetId, "targetId");
    ChangeEventEntity e = new ChangeEventEntity();
    e.setId(UUID.randomUUID());
    e.setEventType(eventType);
    e.setTargetId(targetId);
    e.setTargetType(targetType);
    e.setActorId(actorId);
    e.setDiffSummaryJson(diffSummary == null ? Map.of() : Map.copyOf(diffSummary));
    e.setChangedAt(now);
    return e;
  }

  public void setEnvironmentId(UUID environmentId) {
    this.environmentId = environmentId;
  }
}
