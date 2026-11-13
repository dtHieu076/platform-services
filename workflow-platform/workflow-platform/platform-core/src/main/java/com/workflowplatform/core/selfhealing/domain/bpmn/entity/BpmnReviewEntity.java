package com.workflowplatform.core.selfhealing.domain.bpmn.entity;

import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewStatus;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewTrigger;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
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
@Table(name = "bpmn_reviews")
@Getter
@Setter
@NoArgsConstructor
public class BpmnReviewEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "process_definition_id")
  private UUID processDefinitionId;

  @Column(name = "process_definition_version_id")
  private UUID processDefinitionVersionId;

  @Column(name = "bpmn_process_key", length = 255)
  private String bpmnProcessKey;

  @Column(name = "raw_bpmn_xml", columnDefinition = "TEXT")
  private String rawBpmnXml;

  @Column(name = "raw_bpmn_hash", length = 64)
  private String rawBpmnHash;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "error_context_json", columnDefinition = "jsonb")
  private Map<String, Object> errorContextJson;

  @Column(name = "version_number", nullable = false)
  private int versionNumber;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 16)
  private BpmnReviewStatus status;

  @Enumerated(EnumType.STRING)
  @Column(name = "trigger", nullable = false, length = 16)
  private BpmnReviewTrigger trigger;

  @Column(name = "summary", columnDefinition = "TEXT")
  private String summary;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "provider_snapshot_id")
  private UUID providerSnapshotId;

  @Column(name = "provider_snapshot", length = 64)
  private String providerSnapshot;

  @Column(name = "model_snapshot", length = 128)
  private String modelSnapshot;

  @Column(name = "tokens_prompt", nullable = false)
  private long tokensPrompt;

  @Column(name = "tokens_completion", nullable = false)
  private long tokensCompletion;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "started_at")
  private Instant startedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  public static BpmnReviewEntity createPending(
      UUID envId,
      UUID processDefinitionId,
      UUID versionId,
      int versionNumber,
      BpmnReviewTrigger trigger,
      Instant now) {
    Objects.requireNonNull(envId, "envId");
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(versionId, "versionId");
    BpmnReviewEntity e = new BpmnReviewEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(envId);
    e.setProcessDefinitionId(processDefinitionId);
    e.setProcessDefinitionVersionId(versionId);
    e.setVersionNumber(versionNumber);
    e.setStatus(BpmnReviewStatus.PENDING);
    e.setTrigger(trigger == null ? BpmnReviewTrigger.AUTO_DEPLOY : trigger);
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public static BpmnReviewEntity createForError(
      UUID envId,
      BpmnReviewTrigger trigger,
      String rawBpmnXml,
      String rawBpmnHash,
      Map<String, Object> errorContext,
      Instant now) {
    Objects.requireNonNull(envId, "envId");
    Objects.requireNonNull(trigger, "trigger");
    BpmnReviewEntity e = new BpmnReviewEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(envId);
    e.setStatus(BpmnReviewStatus.PENDING);
    e.setTrigger(trigger);
    e.setBpmnProcessKey(null);
    e.setRawBpmnXml(rawBpmnXml);
    e.setRawBpmnHash(rawBpmnHash);
    e.setErrorContextJson(errorContext == null ? Map.of() : Map.copyOf(errorContext));
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public void start(Instant now) {
    requireStatus(BpmnReviewStatus.PENDING);
    this.status = BpmnReviewStatus.RUNNING;
    this.startedAt = now;
    this.updatedAt = now;
  }

  public void complete(
      String summary,
      UUID providerSnapshotId,
      String provider,
      String model,
      long promptTokens,
      long completionTokens,
      Instant now) {
    requireStatus(BpmnReviewStatus.RUNNING);
    this.status = BpmnReviewStatus.COMPLETED;
    this.summary = summary;
    this.providerSnapshotId = providerSnapshotId;
    this.providerSnapshot = provider;
    this.modelSnapshot = model;
    this.tokensPrompt = promptTokens;
    this.tokensCompletion = completionTokens;
    this.completedAt = now;
    this.updatedAt = now;
  }

  public void fail(String errorMessage, Instant now) {
    if (this.status.isTerminal()) {
      throw new IllegalStateException("REVIEW_ALREADY_TERMINAL:" + status);
    }
    this.status = BpmnReviewStatus.FAILED;
    this.errorMessage = errorMessage == null ? "unknown" : errorMessage;
    this.completedAt = now;
    this.updatedAt = now;
  }

  public boolean isStaleSince(Instant now, long thresholdMinutes) {
    if (status != BpmnReviewStatus.RUNNING || startedAt == null) {
      return false;
    }
    return java.time.Duration.between(startedAt, now).toMinutes() >= thresholdMinutes;
  }

  private void requireStatus(BpmnReviewStatus expected) {
    if (status != expected) {
      throw new IllegalStateException(
          "REVIEW_INVALID_TRANSITION_EXPECTED_" + expected + "_GOT_" + status);
    }
  }
}
