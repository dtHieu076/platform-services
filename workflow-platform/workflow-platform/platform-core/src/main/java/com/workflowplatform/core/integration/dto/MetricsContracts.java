package com.workflowplatform.core.integration.dto;

import com.workflowplatform.core.integration.entity.ServiceMetricsDailyEntity;
import com.workflowplatform.core.integration.entity.ServiceMetricsHourlyEntity;
import com.workflowplatform.core.integration.entity.enums.MetricsGranularity;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

public final class MetricsContracts {

    private MetricsContracts() {
    }

    public record ListServiceMetricsRequest(
            Instant from, Instant to, MetricsGranularity granularity, Boolean comparePrevious) {

        public boolean comparePreviousOrDefault() {
            return Boolean.TRUE.equals(comparePrevious);
        }
    }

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
            Instant bucket) {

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

    public record ServiceMetricsSummary(
            long totalJobs,
            long successCount,
            long failureCount,
            double avgSuccessRate,
            Integer avgP50Ms,
            Integer avgP95Ms,
            Integer avgP99Ms,
            Integer avgMs,
            List<Long> sparklineTotalJobs,
            List<Double> sparklineSuccessRate) {

        public ServiceMetricsSummary {
            sparklineTotalJobs = sparklineTotalJobs == null ? List.of() : List.copyOf(sparklineTotalJobs);
            sparklineSuccessRate = sparklineSuccessRate == null ? List.of() : List.copyOf(sparklineSuccessRate);
        }

        public static ServiceMetricsSummary empty() {
            return new ServiceMetricsSummary(
                    0L, 0L, 0L, 0.0, null, null, null, null, List.of(), List.of());
        }
    }

    public record ServiceMetricsComparison(
            Double throughputDeltaPct, Double successRateDeltaPct, Double p95DeltaPct) {
        public static ServiceMetricsComparison empty() {
            return new ServiceMetricsComparison(null, null, null);
        }
    }

    public record ServiceMetricsRangeResponse(
            Instant from,
            Instant to,
            String granularity,
            List<ServiceMetricsResponse> items,
            List<ServiceMetricsResponse> previousItems,
            ServiceMetricsSummary summary,
            ServiceMetricsComparison comparison) {

        public ServiceMetricsRangeResponse {
            items = items == null ? List.of() : List.copyOf(items);
            previousItems = previousItems == null ? List.of() : List.copyOf(previousItems);
            summary = summary == null ? ServiceMetricsSummary.empty() : summary;
            comparison = comparison == null ? ServiceMetricsComparison.empty() : comparison;
        }
    }
}