package com.workflowplatform.core.selfhealing.domain.performance.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "performance_watch_runs")
@Getter
@Setter
@NoArgsConstructor
public class PerformanceWatchRunEntity {

  public enum Status {
    RUNNING,
    COMPLETED,
    FAILED
  }

  @Id private UUID id;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 16)
  private Status status;

  @Column(name = "elements_scanned", nullable = false)
  private int elementsScanned;

  @Column(name = "insights_created", nullable = false)
  private int insightsCreated;

  @Column(name = "elements_failed", nullable = false)
  private int elementsFailed;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static PerformanceWatchRunEntity start(Instant now) {
    Objects.requireNonNull(now);
    var e = new PerformanceWatchRunEntity();
    e.setId(UUID.randomUUID());
    e.setStartedAt(now);
    e.setStatus(Status.RUNNING);
    e.setCreatedAt(now);
    return e;
  }

  public void complete(Instant now, int scanned, int created) {
    if (status != Status.RUNNING) return;
    this.status = Status.COMPLETED;
    this.completedAt = now;
    this.elementsScanned = Math.max(0, scanned);
    this.insightsCreated = Math.max(0, created);
  }

  public void complete(Instant now, int scanned, int created, int failed) {
    if (status != Status.RUNNING) return;
    this.status = Status.COMPLETED;
    this.completedAt = now;
    this.elementsScanned = Math.max(0, scanned);
    this.insightsCreated = Math.max(0, created);
    this.elementsFailed = Math.max(0, failed);
  }

  public void fail(Instant now, String error) {
    if (status != Status.RUNNING) return;
    this.status = Status.FAILED;
    this.completedAt = now;
    this.errorMessage =
        error == null ? "unknown" : error.length() > 2000 ? error.substring(0, 2000) : error;
  }
}
