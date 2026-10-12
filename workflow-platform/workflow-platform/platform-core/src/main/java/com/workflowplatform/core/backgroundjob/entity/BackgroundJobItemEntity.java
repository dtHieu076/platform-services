package com.workflowplatform.core.backgroundjob.entity;

import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobItemStatus;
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

@Entity
@Table(name = "background_job_items")
@Getter
@Setter
@NoArgsConstructor
public class BackgroundJobItemEntity {

  private static final int ITEM_KEY_MAX_LENGTH = 512;
  private static final int ERROR_MESSAGE_MAX_LENGTH = 4000;

  @Id private UUID id;

  @Column(name = "job_id", nullable = false)
  private UUID jobId;

  @Column(name = "item_key", nullable = false, length = 512)
  private String itemKey;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "processed_at")
  private Instant processedAt;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private Instant createdAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static BackgroundJobItemEntity create(
      UUID jobId, String itemKey, String status, String errorMessage, Instant processedAt) {

    Objects.requireNonNull(jobId, "jobId");
    Objects.requireNonNull(itemKey, "itemKey");

    BackgroundJobItemEntity entity = new BackgroundJobItemEntity();
    entity.setId(UUID.randomUUID());
    entity.setJobId(jobId);
    entity.setItemKey(validateItemKey(itemKey));
    entity.setStatus(BackgroundJobItemStatus.from(status).dbValue());
    entity.setErrorMessage(truncate(errorMessage));
    entity.setProcessedAt(processedAt == null ? Instant.now() : processedAt);
    return entity;
  }

  // ============================================================
  // VALIDATION
  // ============================================================

  private static String validateItemKey(String value) {
    String normalized = value.trim();
    if (normalized.isBlank()) {
      throw new IllegalArgumentException("ITEM_KEY_REQUIRED");
    }
    if (normalized.length() > ITEM_KEY_MAX_LENGTH) {
      throw new IllegalArgumentException("ITEM_KEY_TOO_LONG");
    }
    return normalized;
  }

  private static String truncate(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.length() > ERROR_MESSAGE_MAX_LENGTH
        ? value.substring(0, ERROR_MESSAGE_MAX_LENGTH)
        : value;
  }
}
