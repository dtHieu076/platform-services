package com.workflowplatform.core.selfhealing.domain.incident.entity;

import com.workflowplatform.core.selfhealing.domain.incident.enums.EvidenceGroup;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "failure_findings")
@Getter
@Setter
@NoArgsConstructor
public class FailureFindingEntity {

  @Id private UUID id;

  @Column(name = "failure_id", nullable = false)
  private UUID failureId;

  @Column(name = "evidence_id", nullable = false, length = 32)
  private String evidenceId;

  @Enumerated(EnumType.STRING)
  @Column(name = "evidence_group", nullable = false, length = 32)
  private EvidenceGroup evidenceGroup;

  @Column(name = "content", nullable = false, columnDefinition = "TEXT")
  private String content;

  @Column(name = "data_ref", length = 500)
  private String dataRef;

  @Column(name = "confidence")
  private Double confidence;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static FailureFindingEntity create(
      UUID failureId,
      String evidenceId,
      EvidenceGroup group,
      String content,
      String dataRef,
      Double confidence,
      Instant now) {
    FailureFindingEntity e = new FailureFindingEntity();
    e.setId(UUID.randomUUID());
    e.setFailureId(failureId);
    e.setEvidenceId(evidenceId);
    e.setEvidenceGroup(group);
    e.setContent(content);
    e.setDataRef(dataRef);
    e.setConfidence(confidence);
    e.setCreatedAt(now);
    return e;
  }
}
