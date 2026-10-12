package com.workflowplatform.core.integration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "service_metrics_daily",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_service_metrics_daily",
            columnNames = {"service_id", "metric_date"}))
@Getter
@Setter
@NoArgsConstructor
public class ServiceMetricsDailyEntity {

  @Id private UUID id;

  @Column(name = "service_id", nullable = false)
  private UUID serviceId;

  @Column(name = "metric_date", nullable = false)
  private LocalDate metricDate;

  @Column(name = "total_jobs", nullable = false)
  private long totalJobs;

  @Column(name = "success_count", nullable = false)
  private long successCount;

  @Column(name = "failure_count", nullable = false)
  private long failureCount;

  @Column(name = "p50_ms")
  private Integer p50Ms;

  @Column(name = "p95_ms")
  private Integer p95Ms;

  @Column(name = "p99_ms")
  private Integer p99Ms;

  @Column(name = "avg_ms")
  private Integer avgMs;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static ServiceMetricsDailyEntity createNew(UUID serviceId, LocalDate date, Instant now) {
    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(date, "date");
    Objects.requireNonNull(now, "now");

    ServiceMetricsDailyEntity entity = new ServiceMetricsDailyEntity();
    entity.setId(UUID.randomUUID());
    entity.setServiceId(serviceId);
    entity.setMetricDate(date);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    return entity;
  }

  public void apply(
      long totalJobs,
      long successCount,
      long failureCount,
      Integer p50Ms,
      Integer p95Ms,
      Integer p99Ms,
      Integer avgMs,
      Instant now) {
    this.totalJobs = totalJobs;
    this.successCount = successCount;
    this.failureCount = failureCount;
    this.p50Ms = p50Ms;
    this.p95Ms = p95Ms;
    this.p99Ms = p99Ms;
    this.avgMs = avgMs;
    this.updatedAt = now;
  }
}
