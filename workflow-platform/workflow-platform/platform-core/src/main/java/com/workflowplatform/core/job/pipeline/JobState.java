package com.workflowplatform.core.job.pipeline;

import java.time.Instant;
import java.util.UUID;

/**
 * State bất biến của một JOB trong RocksDB.
 *
 * <p>Reducer ghi state này; ProjectionWorker đọc để UPSERT sang PostgreSQL.
 */
public record JobState(
    long zeebeKey,
    String status,
    String intent,
    String worker,
    String workerInstanceId,
    UUID lockedByServiceId,
    String lockedByServiceName,
    Instant lockExpiryTime,
    int retries,
    int retryCount,
    Integer retryRemaining,
    String errorCode,
    String errorMessage,
    Long processInstanceKey,
    UUID processInstanceId,
    String processKey,
    String businessKey,
    UUID processDefinitionId,
    Long elementInstanceKey,
    String elementId,
    String elementName,
    UUID topicId,
    String topicName,
    String bpmnProcessId,
    Instant createdAt,
    Instant activatedAt,
    Instant completedAt,
    Instant failedAt,
    Instant canceledAt,
    Integer processingDurationMs,
    UUID environmentId,
    long lastPosition) {

  /** Tạo state ban đầu khi record đầu tiên cho job key đến. */
  public static JobState initial(long zeebeKey, UUID environmentId, Instant at, long pos) {
    return new JobState(
        zeebeKey,
        "pending",
        null,
        null,
        null,
        null,
        null,
        null,
        0,
        0,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        at,
        null,
        null,
        null,
        null,
        null,
        environmentId,
        pos);
  }

  /** Cập nhật status + timing + lỗi. */
  public JobState withStatus(String newStatus, String newIntent, Instant at, long pos) {
    Instant activated = this.activatedAt;
    Instant completed = this.completedAt;
    Instant failed = this.failedAt;
    Instant canceled = this.canceledAt;

    switch (newIntent == null ? "" : newIntent) {
      case "ACTIVATED" -> activated = at;
      case "COMPLETED" -> completed = at;
      case "FAILED" -> failed = at;
      case "CANCELED" -> canceled = at;
      default -> {}
    }

    return new JobState(
        zeebeKey,
        newStatus,
        newIntent,
        worker,
        workerInstanceId,
        lockedByServiceId,
        lockedByServiceName,
        lockExpiryTime,
        retries,
        retryCount,
        retryRemaining,
        errorCode,
        errorMessage,
        processInstanceKey,
        processInstanceId,
        processKey,
        businessKey,
        processDefinitionId,
        elementInstanceKey,
        elementId,
        elementName,
        topicId,
        topicName,
        bpmnProcessId,
        createdAt,
        activated,
        completed,
        failed,
        canceled,
        processingDurationMs,
        environmentId,
        pos);
  }
}
