package com.workflowplatform.core.integration.dto.response;

import com.workflowplatform.core.integration.entity.ServiceMetricsDailyEntity;
import com.workflowplatform.core.integration.entity.ServiceMetricsHourlyEntity;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public record ServiceMetricsResponse(
    LocalDate date,
    long totalJobs,
    long successCount,
    long failureCount,
    double successRate,
    Integer p50Ms,
    Integer p95Ms,
    Integer p99Ms,
    Integer avgMs,
    /** Null khi granularity là day/week/month. Có giá trị khi granularity=hour. */
    Instant bucket) {

  // ---- Factory cũ (giữ nguyên signature) ----

  public static ServiceMetricsResponse fromEntity(ServiceMetricsDailyEntity e) {
    long total = e.getTotalJobs();
    double rate = total == 0L ? 0.0 : (double) e.getSuccessCount() / total;
    return new ServiceMetricsResponse(
        e.getMetricDate(),
        total,
        e.getSuccessCount(),
        e.getFailureCount(),
        rate,
        e.getP50Ms(),
        e.getP95Ms(),
        e.getP99Ms(),
        e.getAvgMs(),
        null);
  }

  // ---- Factory mới cho hourly ----

  public static ServiceMetricsResponse fromHourly(ServiceMetricsHourlyEntity e) {
    long total = e.getTotalJobs();
    double rate = total == 0L ? 0.0 : (double) e.getSuccessCount() / total;
    LocalDate d = LocalDate.ofInstant(e.getMetricHour(), ZoneOffset.UTC);
    return new ServiceMetricsResponse(
        d,
        total,
        e.getSuccessCount(),
        e.getFailureCount(),
        rate,
        e.getP50Ms(),
        e.getP95Ms(),
        e.getP99Ms(),
        e.getAvgMs(),
        e.getMetricHour());
  }

  // ---- Factory cho bucket đã rollup (week/month) ----

  public static ServiceMetricsResponse rollup(
      LocalDate bucketDate,
      long totalJobs,
      long successCount,
      long failureCount,
      Integer p50Ms,
      Integer p95Ms,
      Integer p99Ms,
      Integer avgMs) {
    double rate = totalJobs == 0L ? 0.0 : (double) successCount / totalJobs;
    return new ServiceMetricsResponse(
        bucketDate, totalJobs, successCount, failureCount, rate, p50Ms, p95Ms, p99Ms, avgMs, null);
  }
}
