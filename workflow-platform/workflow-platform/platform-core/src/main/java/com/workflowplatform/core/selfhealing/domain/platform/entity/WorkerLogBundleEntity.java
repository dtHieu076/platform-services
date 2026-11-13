package com.workflowplatform.core.selfhealing.domain.platform.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "worker_log_bundles")
@Getter
@Setter
@NoArgsConstructor
public class WorkerLogBundleEntity {

  @Id private UUID id;

  @Column(name = "job_key", nullable = false)
  private Long jobKey;

  @Column(name = "worker_id", length = 255)
  private String workerId;

  @Column(name = "captured_at", nullable = false)
  private Instant capturedAt;

  @Column(name = "log_lines_text", columnDefinition = "TEXT")
  private String logLinesText;

  @Column(name = "stack_trace_text", columnDefinition = "TEXT")
  private String stackTraceText;

  @Column(name = "source", nullable = false, length = 16)
  private String source;

  @Column(name = "redaction_applied", nullable = false)
  private boolean redactionApplied;

  public static WorkerLogBundleEntity create(
      Long jobKey,
      String workerId,
      String logLinesText,
      String stackTraceText,
      String source,
      boolean redactionApplied,
      Instant now) {
    Objects.requireNonNull(jobKey, "jobKey");
    WorkerLogBundleEntity e = new WorkerLogBundleEntity();
    e.setId(UUID.randomUUID());
    e.setJobKey(jobKey);
    e.setWorkerId(workerId);
    e.setLogLinesText(logLinesText);
    e.setStackTraceText(stackTraceText);
    e.setSource(source == null ? "PUSH" : source);
    e.setRedactionApplied(redactionApplied);
    e.setCapturedAt(now);
    return e;
  }
}
