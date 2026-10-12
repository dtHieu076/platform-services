package com.workflowplatform.core.topic.entity;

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

@Entity
@Table(name = "topic_configs")
@Getter
@Setter
@NoArgsConstructor
public class TopicConfigEntity {

  private static final int MAX_RETRY_MIN = 0;
  private static final int MAX_RETRY_MAX = 100;
  private static final long BACKOFF_MIN = 0L;
  private static final long BACKOFF_MAX = 86_400_000L; // 1 day
  private static final long TIMEOUT_MIN = 1L;
  private static final long TIMEOUT_MAX = 86_400_000L; // 1 day

  private static final int DEFAULT_MAX_RETRY = 3;
  private static final long DEFAULT_BACKOFF_MILLIS = 1000L;
  private static final long DEFAULT_TIMEOUT_MILLIS = 30_000L;

  @Id private UUID id;

  @Column(name = "topic_id", nullable = false)
  private UUID topicId;

  @Column(name = "max_retry_count")
  private Integer maxRetryCount;

  @Column(name = "retry_backoff_millis")
  private Long retryBackoffMillis;

  @Column(name = "retry_timeout_millis")
  private Long retryTimeoutMillis;

  @Column(name = "updated_at")
  private Instant updatedAt;

  @Column(name = "updated_by")
  private UUID updatedBy;

  // ============================================================
  // FACTORY
  // ============================================================

  public static TopicConfigEntity createDefault(UUID topicId) {
    Objects.requireNonNull(topicId, "topicId");

    TopicConfigEntity entity = new TopicConfigEntity();
    entity.setId(UUID.randomUUID());
    entity.setTopicId(topicId);
    entity.setMaxRetryCount(DEFAULT_MAX_RETRY);
    entity.setRetryBackoffMillis(DEFAULT_BACKOFF_MILLIS);
    entity.setRetryTimeoutMillis(DEFAULT_TIMEOUT_MILLIS);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void updateRetryPolicy(
      Integer maxRetryCount,
      Long retryBackoffMillis,
      Long retryTimeoutMillis,
      UUID updatedBy,
      Instant now) {

    Objects.requireNonNull(updatedBy, "updatedBy");
    Objects.requireNonNull(now, "now");

    Integer normalizedMaxRetry =
        maxRetryCount == null ? DEFAULT_MAX_RETRY : validateMaxRetry(maxRetryCount);
    Long normalizedBackoff =
        retryBackoffMillis == null ? DEFAULT_BACKOFF_MILLIS : validateBackoff(retryBackoffMillis);
    Long normalizedTimeout =
        retryTimeoutMillis == null ? DEFAULT_TIMEOUT_MILLIS : validateTimeout(retryTimeoutMillis);

    // Business rule: backoff không được vượt timeout
    if (normalizedBackoff > normalizedTimeout) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "TOPIC_BACKOFF_MUST_NOT_EXCEED_TIMEOUT");
    }

    // Business rule: nếu maxRetryCount = 0 thì backoff phải = 0
    if (normalizedMaxRetry == 0 && normalizedBackoff > 0) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "TOPIC_BACKOFF_REQUIRES_RETRIES");
    }

    this.maxRetryCount = normalizedMaxRetry;
    this.retryBackoffMillis = normalizedBackoff;
    this.retryTimeoutMillis = normalizedTimeout;
    this.updatedAt = now;
    this.updatedBy = updatedBy;
  }

  // ============================================================
  // VALIDATION HELPERS
  // ============================================================

  private static Integer validateMaxRetry(Integer value) {
    if (value < MAX_RETRY_MIN || value > MAX_RETRY_MAX) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "TOPIC_MAX_RETRY_COUNT_OUT_OF_RANGE");
    }
    return value;
  }

  private static Long validateBackoff(Long value) {
    if (value < BACKOFF_MIN || value > BACKOFF_MAX) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "TOPIC_RETRY_BACKOFF_OUT_OF_RANGE");
    }
    return value;
  }

  private static Long validateTimeout(Long value) {
    if (value <= BACKOFF_MIN || value > TIMEOUT_MAX) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "TOPIC_RETRY_TIMEOUT_OUT_OF_RANGE");
    }
    return value;
  }
}
