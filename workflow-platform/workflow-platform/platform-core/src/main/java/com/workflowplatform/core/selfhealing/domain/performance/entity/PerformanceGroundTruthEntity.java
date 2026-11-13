package com.workflowplatform.core.selfhealing.domain.performance.entity;

import com.workflowplatform.core.selfhealing.domain.performance.enums.DiagnosisType;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "performance_ground_truth")
public class PerformanceGroundTruthEntity {

  public enum Source {
    MANUAL,
    POSTMORTEM
  }

  @Id
  @Column(name = "id", nullable = false, updatable = false)
  private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "element_id", nullable = false, length = 255)
  private String elementId;

  @Column(name = "job_type", nullable = false, length = 255)
  private String jobType;

  @Column(name = "process_key", nullable = false)
  private String processKey;

  @Column(name = "time_window_start", nullable = false)
  private Instant timeWindowStart;

  @Column(name = "time_window_end", nullable = false)
  private Instant timeWindowEnd;

  @Enumerated(EnumType.STRING)
  @Column(name = "expected_diagnosis", nullable = false, length = 32)
  private DiagnosisType expectedDiagnosis;

  @Enumerated(EnumType.STRING)
  @Column(name = "source", nullable = false, length = 16)
  private Source source;

  @Column(name = "labeled_by", nullable = false)
  private String labeledBy;

  @Column(name = "labeled_at", nullable = false)
  private Instant labeledAt;

  protected PerformanceGroundTruthEntity() {}

  public PerformanceGroundTruthEntity(
      UUID environmentId,
      UUID processDefinitionId,
      String elementId,
      String jobType,
      String processKey,
      Instant timeWindowStart,
      Instant timeWindowEnd,
      DiagnosisType expectedDiagnosis,
      Source source,
      String labeledBy) {
    this.id = UUID.randomUUID();
    this.environmentId = environmentId;
    this.processDefinitionId = processDefinitionId;
    this.elementId = elementId;
    this.jobType = jobType;
    this.processKey = processKey;
    this.timeWindowStart = timeWindowStart;
    this.timeWindowEnd = timeWindowEnd;
    this.expectedDiagnosis = expectedDiagnosis;
    this.source = source;
    this.labeledBy = labeledBy;
    this.labeledAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public UUID getEnvironmentId() {
    return environmentId;
  }

  public UUID getProcessDefinitionId() {
    return processDefinitionId;
  }

  public String getElementId() {
    return elementId;
  }

  public String getJobType() {
    return jobType;
  }

  public String getProcessKey() {
    return processKey;
  }

  public Instant getTimeWindowStart() {
    return timeWindowStart;
  }

  public Instant getTimeWindowEnd() {
    return timeWindowEnd;
  }

  public DiagnosisType getExpectedDiagnosis() {
    return expectedDiagnosis;
  }

  public Source getSource() {
    return source;
  }

  public String getLabeledBy() {
    return labeledBy;
  }

  public Instant getLabeledAt() {
    return labeledAt;
  }
}
