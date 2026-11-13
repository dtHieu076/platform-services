package com.workflowplatform.core.selfhealing.domain.incident.entity;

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

@Entity
@Table(name = "failure_instances")
@Getter
@Setter
@NoArgsConstructor
public class FailureInstanceEntity {

  @Id private UUID id;

  @Column(name = "failure_id", nullable = false)
  private UUID failureId;

  @Column(name = "process_instance_id", nullable = false)
  private UUID processInstanceId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "evidence_summary", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> evidenceSummary;

  @Column(name = "detected_at", nullable = false)
  private Instant detectedAt;

  public static FailureInstanceEntity create(
      UUID failureId, UUID processInstanceId, Map<String, Object> summary, Instant now) {
    Objects.requireNonNull(failureId, "failureId");
    Objects.requireNonNull(processInstanceId, "processInstanceId");
    FailureInstanceEntity e = new FailureInstanceEntity();
    e.setId(UUID.randomUUID());
    e.setFailureId(failureId);
    e.setProcessInstanceId(processInstanceId);
    e.setEvidenceSummary(summary == null ? Map.of() : Map.copyOf(summary));
    e.setDetectedAt(now);
    return e;
  }
}
