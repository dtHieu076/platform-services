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

@Entity
@Table(name = "job_records")
@Getter
@Setter
@NoArgsConstructor
public class JobRecordEntity {

  @Id private UUID id;

  @Column(name = "zeebe_job_key", nullable = false, unique = true)
  private Long zeebeJobKey;

  @Column(name = "process_instance_id")
  private UUID processInstanceId;

  @Column(name = "element_id", length = 255)
  private String elementId;

  @Column(name = "topic_name", length = 255)
  private String topicName;

  @Column(name = "worker_id", length = 255)
  private String workerId;

  @Column(name = "service_id")
  private UUID serviceId;

  @Column(name = "state", nullable = false, length = 32)
  private String state;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Column(name = "retry_remaining")
  private Integer retryRemaining;

  @Column(name = "error_class", length = 255)
  private String errorClass;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "duration_ms")
  private Integer durationMs;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "metadata_json", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> metadataJson;

  @Column(name = "worker_log_bundle_ref")
  private UUID workerLogBundleRef;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "activated_at")
  private Instant activatedAt;

  @Column(name = "sent_to_worker_at")
  private Instant sentToWorkerAt;

  @Column(name = "worker_received_at")
  private Instant workerReceivedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "failed_at")
  private Instant failedAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static JobRecordEntity create(Long jobKey, String topicName, Instant now) {
    Objects.requireNonNull(jobKey, "jobKey");
    JobRecordEntity e = new JobRecordEntity();
    e.setId(UUID.randomUUID());
    e.setZeebeJobKey(jobKey);
    e.setTopicName(topicName);
    e.setState("CREATED");
    e.setMetadataJson(Map.of());
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public void markActivated(
      UUID processInstanceId,
      String elementId,
      int retryCount,
      Integer retryRemaining,
      Instant at) {
    this.processInstanceId = processInstanceId;
    this.elementId = elementId;
    this.retryCount = retryCount;
    this.retryRemaining = retryRemaining;
    this.activatedAt = at;
    this.state = "ACTIVATED";
    this.updatedAt = at;
  }

  public void markSentToWorker(String workerId, UUID serviceId, Instant at) {
    this.workerId = workerId;
    this.serviceId = serviceId;
    this.sentToWorkerAt = at;
    this.state = "SENT";
    this.updatedAt = at;
  }

  public void markWorkerReceived(Instant at) {
    this.workerReceivedAt = at;
    this.state = "RECEIVED";
    this.updatedAt = at;
  }

  public void markCompleted(Integer durationMs, Instant at) {
    this.completedAt = at;
    this.durationMs = durationMs;
    this.state = "COMPLETED";
    this.updatedAt = at;
  }

  public void markFailed(String errorClass, String errorMessage, Integer durationMs, Instant at) {
    this.failedAt = at;
    this.errorClass = errorClass;
    this.errorMessage = errorMessage;
    this.durationMs = durationMs;
    this.state = "FAILED";
    this.updatedAt = at;
  }

  public void attachLogBundle(UUID bundleRef, Instant at) {
    this.workerLogBundleRef = bundleRef;
    this.updatedAt = at;
  }
}
