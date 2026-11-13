package com.workflowplatform.core.selfhealing.domain.platform.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stat_buckets")
@Getter
@Setter
@NoArgsConstructor
public class StatBucketEntity {

  @Id private UUID id;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "element_id", nullable = false, length = 255)
  private String elementId;

  @Column(name = "job_type", nullable = false, length = 255)
  private String jobType;

  @Column(name = "bucket_start", nullable = false)
  private Instant bucketStart;

  @Column(name = "bucket_duration_minutes", nullable = false)
  private int bucketDurationMinutes;

  @Column(name = "total_jobs", nullable = false)
  private long totalJobs;

  @Column(name = "failed_jobs", nullable = false)
  private long failedJobs;

  @Column(name = "p50_ms")
  private Integer p50Ms;

  @Column(name = "p95_ms")
  private Integer p95Ms;

  @Column(name = "p99_ms")
  private Integer p99Ms;

  @Column(name = "avg_ms")
  private Integer avgMs;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static StatBucketEntity create(
      UUID processDefinitionId,
      String elementId,
      String jobType,
      Instant bucketStart,
      int bucketDurationMinutes,
      Instant now) {
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    StatBucketEntity e = new StatBucketEntity();
    e.setId(UUID.randomUUID());
    e.setProcessDefinitionId(processDefinitionId);
    e.setElementId(elementId);
    e.setJobType(jobType);
    e.setBucketStart(bucketStart);
    e.setBucketDurationMinutes(bucketDurationMinutes);
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public void apply(
      long totalJobs,
      long failedJobs,
      Integer p50Ms,
      Integer p95Ms,
      Integer p99Ms,
      Integer avgMs,
      Instant now) {
    this.totalJobs = totalJobs;
    this.failedJobs = failedJobs;
    this.p50Ms = p50Ms;
    this.p95Ms = p95Ms;
    this.p99Ms = p99Ms;
    this.avgMs = avgMs;
    this.updatedAt = now;
  }
}
