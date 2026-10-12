package com.workflowplatform.core.backgroundjob.entity;

import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobStatus;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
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
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "background_jobs")
@Getter
@Setter
@NoArgsConstructor
public class BackgroundJobEntity {

  private static final int ERROR_MESSAGE_MAX_LENGTH = 4000;

  @Id private UUID id;

  @Column(name = "job_type", nullable = false, length = 50)
  private String jobType;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> payload;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "result", columnDefinition = "jsonb")
  private Map<String, Object> result;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "matched_count")
  private Integer matchedCount;

  @Column(name = "affected_count")
  private Integer affectedCount;

  @Column(name = "failed_count")
  private Integer failedCount;

  @Column(name = "processed_count")
  private Integer processedCount;

  @Column(name = "created_by")
  private UUID createdBy;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "started_at")
  private Instant startedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static BackgroundJobEntity createQueued(
      BackgroundJobType jobType, Map<String, Object> payload, UUID createdBy, Instant now) {

    Objects.requireNonNull(jobType, "jobType");
    Objects.requireNonNull(now, "now");

    BackgroundJobEntity entity = new BackgroundJobEntity();
    entity.setId(UUID.randomUUID());
    entity.setJobType(jobType.dbValue());
    entity.setStatus(BackgroundJobStatus.QUEUED.dbValue());
    entity.setPayload(payload == null ? Map.of() : Map.copyOf(payload));
    entity.setResult(null);
    entity.setErrorMessage(null);
    entity.setMatchedCount(0);
    entity.setAffectedCount(0);
    entity.setFailedCount(0);
    entity.setProcessedCount(0);
    entity.setCreatedBy(createdBy);
    entity.setCreatedAt(now);
    entity.setStartedAt(null);
    entity.setCompletedAt(null);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Claim job: QUEUED → RUNNING. Chỉ job ở trạng thái QUEUED mới claim được. */
  public void start(Instant now) {
    requireStatus(BackgroundJobStatus.QUEUED, "JOB_NOT_QUEUED");
    Objects.requireNonNull(now, "now");

    this.status = BackgroundJobStatus.RUNNING.dbValue();
    this.startedAt = now;
  }

  /** Complete job: RUNNING → COMPLETED. Cập nhật result + processedCount. */
  public void complete(Map<String, Object> result, Integer processedCount, Instant now) {
    requireStatus(BackgroundJobStatus.RUNNING, "JOB_NOT_RUNNING");
    Objects.requireNonNull(now, "now");

    this.status = BackgroundJobStatus.COMPLETED.dbValue();
    this.result = result == null ? null : Map.copyOf(result);
    if (processedCount != null) {
      this.processedCount = processedCount;
    }
    this.completedAt = now;
  }

  /**
   * Fail job: RUNNING → FAILED (hoặc QUEUED → FAILED nếu fail ngay). Code cũ check chỉ "đã
   * terminal" → throw.
   */
  public void fail(String error, Instant now) {
    BackgroundJobStatus current = statusEnum();
    if (current.isTerminal()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "JOB_ALREADY_FINISHED");
    }
    Objects.requireNonNull(error, "error");
    Objects.requireNonNull(now, "now");

    this.status = BackgroundJobStatus.FAILED.dbValue();
    this.errorMessage = truncate(error);
    this.completedAt = now;
  }

  /** Cancel job: chỉ QUEUED mới cancel được. */
  public void cancel(Instant now) {
    BackgroundJobStatus current = statusEnum();
    if (current.isTerminal()) {
      throw BusinessException.of(ErrorCode.INSTANCE_ALREADY_ENDED, "JOB_ALREADY_FINISHED");
    }
    Objects.requireNonNull(now, "now");

    this.status = BackgroundJobStatus.CANCELLED.dbValue();
    this.completedAt = now;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public BackgroundJobStatus statusEnum() {
    return BackgroundJobStatus.from(this.status);
  }

  public BackgroundJobType typeEnum() {
    return BackgroundJobType.from(this.jobType);
  }

  public boolean isTerminal() {
    return statusEnum().isTerminal();
  }

  // ============================================================
  // INTERNAL
  // ============================================================

  private void requireStatus(BackgroundJobStatus expected, String message) {
    if (!expected.equals(statusEnum())) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, message);
    }
  }

  private static String truncate(String value) {
    String normalized = value == null || value.isBlank() ? "Unknown failure" : value;
    return normalized.length() > ERROR_MESSAGE_MAX_LENGTH
        ? normalized.substring(0, ERROR_MESSAGE_MAX_LENGTH)
        : normalized;
  }
}
