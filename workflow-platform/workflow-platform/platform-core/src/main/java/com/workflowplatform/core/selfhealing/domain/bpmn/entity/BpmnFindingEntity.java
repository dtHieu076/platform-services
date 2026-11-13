package com.workflowplatform.core.selfhealing.domain.bpmn.entity;

import com.workflowplatform.core.selfhealing.domain.bpmn.enums.AntiPatternSeverity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.FindingReviewStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bpmn_findings")
@Getter
@Setter
@NoArgsConstructor
public class BpmnFindingEntity {

  @Id private UUID id;

  @Column(name = "review_id", nullable = false)
  private UUID reviewId;

  @Column(name = "rule_id", nullable = false, length = 64)
  private String ruleId;

  @Enumerated(EnumType.STRING)
  @Column(name = "severity", nullable = false, length = 16)
  private AntiPatternSeverity severity;

  @Column(name = "element_id", length = 255)
  private String elementId;

  @Column(name = "element_name", length = 255)
  private String elementName;

  @Column(name = "title", nullable = false, columnDefinition = "TEXT")
  private String title;

  @Column(name = "impact", columnDefinition = "TEXT")
  private String impact;

  @Column(name = "suggested_patch", columnDefinition = "TEXT")
  private String suggestedPatch;

  @Column(name = "confidence")
  private Double confidence;

  @Column(name = "priority", nullable = false)
  private int priority;

  @Enumerated(EnumType.STRING)
  @Column(name = "review_status", nullable = false, length = 16)
  private FindingReviewStatus reviewStatus;

  @Column(name = "reviewed_by")
  private UUID reviewedBy;

  @Column(name = "reviewed_at")
  private Instant reviewedAt;

  @Column(name = "review_note", columnDefinition = "TEXT")
  private String reviewNote;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static BpmnFindingEntity create(
      UUID reviewId,
      String ruleId,
      AntiPatternSeverity severity,
      String elementId,
      String elementName,
      String title,
      String impact,
      String suggestedPatch,
      Double confidence,
      int priority,
      Instant now) {
    Objects.requireNonNull(reviewId, "reviewId");
    Objects.requireNonNull(ruleId, "ruleId");
    BpmnFindingEntity e = new BpmnFindingEntity();
    e.setId(UUID.randomUUID());
    e.setReviewId(reviewId);
    e.setRuleId(ruleId);
    e.setSeverity(severity == null ? AntiPatternSeverity.MEDIUM : severity);
    e.setElementId(elementId);
    e.setElementName(elementName);
    e.setTitle(title == null ? "" : title);
    e.setImpact(impact);
    e.setSuggestedPatch(suggestedPatch);
    e.setConfidence(confidence);
    e.setPriority(Math.max(1, priority));
    e.setReviewStatus(FindingReviewStatus.OPEN);
    e.setCreatedAt(now);
    return e;
  }

  public void accept(UUID actorId, String note, Instant now) {
    requireOpen();
    this.reviewStatus = FindingReviewStatus.ACCEPTED;
    this.reviewedBy = actorId;
    this.reviewNote = note;
    this.reviewedAt = now;
  }

  public void dismiss(UUID actorId, String note, Instant now) {
    requireOpen();
    this.reviewStatus = FindingReviewStatus.DISMISSED;
    this.reviewedBy = actorId;
    this.reviewNote = note;
    this.reviewedAt = now;
  }

  private void requireOpen() {
    if (this.reviewStatus != FindingReviewStatus.OPEN) {
      throw new IllegalStateException("FINDING_ALREADY_REVIEWED:" + reviewStatus);
    }
  }
}
