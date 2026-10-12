package com.workflowplatform.core.incident.entity;

import com.workflowplatform.core.incident.entity.enums.IncidentStatus;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "incidents")
@Getter
@Setter
@NoArgsConstructor
public class IncidentEntity {

  private static final int RESOLUTION_NOTE_MIN_LENGTH = 10;

  @Id private UUID id;

  @Column(name = "zeebe_incident_key")
  private Long zeebeIncidentKey;

  @Column(name = "process_instance_id", nullable = false)
  private UUID processInstanceId;

  @Column(name = "process_definition_id")
  private UUID processDefinitionId;

  @Column(name = "topic_id")
  private UUID topicId;

  @Column(name = "job_id")
  private UUID jobId;

  @Column(name = "zeebe_job_key")
  private Long zeebeJobKey;

  @Column(name = "element_instance_key")
  private Long elementInstanceKey;

  @Column(name = "element_id")
  private String elementId;

  @Column(name = "incident_type")
  private String incidentType;

  @Column(name = "incident_message", columnDefinition = "TEXT")
  private String incidentMessage;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @Column(name = "retry_attempts")
  private Integer retryAttempts;

  @Column(name = "last_retry_at")
  private Instant lastRetryAt;

  @Column(name = "resolved_at")
  private Instant resolvedAt;

  @Column(name = "resolved_by")
  private UUID resolvedBy;

  @Column(name = "resolution_note", columnDefinition = "TEXT")
  private String resolutionNote;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "position", nullable = false)
  private long position;

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Retry incident: OPEN/RETRYING → RETRYING, tăng retryAttempts. Throw nếu đã RESOLVED. */
  public void retry(Instant now) {
    ensureNotResolved();
    Objects.requireNonNull(now, "now");

    this.status = IncidentStatus.RETRYING.dbValue();
    this.retryAttempts = (this.retryAttempts == null ? 0 : this.retryAttempts) + 1;
    this.lastRetryAt = now;
  }

  /**
   * Resolve incident: OPEN/RETRYING → RESOLVED. Validate reason (≥10 ký tự). Throw nếu đã RESOLVED.
   */
  public void resolve(UUID actorId, String note, Instant now) {
    ensureNotResolved();
    validateResolutionNote(note);
    Objects.requireNonNull(actorId, "actorId");
    Objects.requireNonNull(now, "now");

    this.status = IncidentStatus.RESOLVED.dbValue();
    this.resolvedAt = now;
    this.resolvedBy = actorId;
    this.resolutionNote = note.trim();
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public IncidentStatus statusEnum() {
    return IncidentStatus.from(this.status);
  }

  public boolean isResolved() {
    return statusEnum().isResolved();
  }

  // ============================================================
  // INTERNAL VALIDATION
  // ============================================================

  private void ensureNotResolved() {
    if (isResolved()) {
      throw BusinessException.of(
          ErrorCode.INCIDENT_ALREADY_RESOLVED, "Incident has already been resolved");
    }
  }

  private void validateResolutionNote(String note) {
    if (note == null || note.trim().length() < RESOLUTION_NOTE_MIN_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Resolution note must be at least " + RESOLUTION_NOTE_MIN_LENGTH + " characters");
    }
  }
}
