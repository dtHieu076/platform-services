package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.MetricsContracts.ListServiceMetricsRequest;
import com.workflowplatform.core.integration.dto.MetricsContracts.ServiceMetricsComparison;
import com.workflowplatform.core.integration.dto.MetricsContracts.ServiceMetricsRangeResponse;
import com.workflowplatform.core.integration.dto.MetricsContracts.ServiceMetricsResponse;
import com.workflowplatform.core.integration.dto.MetricsContracts.ServiceMetricsSummary;
import com.workflowplatform.core.integration.entity.enums.MetricsGranularity;
import com.workflowplatform.core.integration.integration.port.ServiceMetricsAggregationPort;
import com.workflowplatform.core.integration.integration.port.ServiceMetricsAggregationPort.ServiceMetricsAggregation;
import com.workflowplatform.core.integration.repository.ServiceMetricsDailyRepository;
import com.workflowplatform.core.integration.repository.ServiceMetricsHourlyRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceMetricsService {

    private static final int MAX_DAYS = 366;
    private static final Duration MAX_RANGE = Duration.ofDays(366);
    private static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(5);
    private static final Duration HOURLY_THRESHOLD = Duration.ofHours(48);
    private static final Duration DAILY_THRESHOLD = Duration.ofDays(90);
    private static final Duration WEEKLY_THRESHOLD = Duration.ofDays(365);

    private final ServiceRepository services;
    private final ServiceMetricsDailyRepository dailyMetrics;
    private final ServiceMetricsHourlyRepository hourlyMetrics;
    private final ServiceMetricsAggregationPort metricsAggregation;

    public List<ServiceMetricsResponse> list(UUID environmentId, UUID serviceId, int days) {
        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(serviceId, "serviceId");

        requireServiceExists(environmentId, serviceId);

        int safeDays = days <= 0 ? 7 : Math.min(days, MAX_DAYS);
        LocalDate since = LocalDate.now(ZoneOffset.UTC).minusDays(safeDays);

        return dailyMetrics
                .findByServiceIdAndMetricDateGreaterThanEqualOrderByMetricDateAsc(serviceId, since)
                .stream()
                .map(ServiceMetricsResponse::fromEntity)
                .toList();
    }

    public ServiceMetricsRangeResponse listRange(
            UUID environmentId, UUID serviceId, ListServiceMetricsRequest request) {

        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(serviceId, "serviceId");
        Objects.requireNonNull(request, "request");

        requireServiceExists(environmentId, serviceId);

        validateRange(request.from(), request.to());
        MetricsGranularity granularity = resolveGranularity(request.from(), request.to(), request.granularity());

        List<ServiceMetricsResponse> items = loadItems(serviceId, request.from(), request.to(), granularity);

        List<ServiceMetricsResponse> previousItems = List.of();
        ServiceMetricsComparison comparison = ServiceMetricsComparison.empty();

        if (request.comparePreviousOrDefault()) {
            Duration range = Duration.between(request.from(), request.to());
            Instant prevTo = request.from();
            Instant prevFrom = request.from().minus(range);
            previousItems = loadItems(serviceId, prevFrom, prevTo, granularity);

            ServiceMetricsSummary currentSummary = summarize(items);
            ServiceMetricsSummary previousSummary = summarize(previousItems);
            comparison = compare(currentSummary, previousSummary);
        }

        return new ServiceMetricsRangeResponse(
                request.from(),
                request.to(),
                granularity.dbValue(),
                items,
                previousItems,
                summarize(items),
                comparison);
    }

    // ============================================================
    // INTERNAL — RANGE / GRANULARITY (từ RangeResolver)
    // ============================================================

    private void validateRange(Instant from, Instant to) {
        if (from == null || to == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_REQUIRED");
        }
        if (from.isAfter(to)) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_INVALID");
        }
        if (Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_TOO_LARGE");
        }
        if (to.isAfter(Instant.now().plus(FUTURE_TOLERANCE))) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_FUTURE_TO_INVALID");
        }
    }

    private MetricsGranularity resolveGranularity(
            Instant from, Instant to, MetricsGranularity requested) {
        if (requested != null)
            return requested;
        Duration range = Duration.between(from, to);
        if (range.compareTo(HOURLY_THRESHOLD) <= 0)
            return MetricsGranularity.HOUR;
        if (range.compareTo(DAILY_THRESHOLD) <= 0)
            return MetricsGranularity.DAY;
        if (range.compareTo(WEEKLY_THRESHOLD) <= 0)
            return MetricsGranularity.WEEK;
        return MetricsGranularity.MONTH;
    }

    // ============================================================
    // INTERNAL — LOAD ITEMS
    // ============================================================

    private List<ServiceMetricsResponse> loadItems(
            UUID serviceId, Instant from, Instant to, MetricsGranularity granularity) {
        return switch (granularity) {
            case HOUR -> loadHourly(serviceId, from, to);
            case DAY -> loadDaily(serviceId, from, to);
            case WEEK -> rollup(loadDaily(serviceId, from, to), this::weekBucket);
            case MONTH -> rollup(loadDaily(serviceId, from, to), this::monthBucket);
        };
    }

    private List<ServiceMetricsResponse> loadHourly(UUID serviceId, Instant from, Instant to) {
        List<ServiceMetricsResponse> rows = hourlyMetrics.findByServiceIdAndMetricHourBetween(serviceId, from, to)
                .stream()
                .map(ServiceMetricsResponse::fromHourly)
                .toList();
        return rows.isEmpty() ? buildHourlyFromJobs(serviceId, from, to) : rows;
    }

    private List<ServiceMetricsResponse> loadDaily(UUID serviceId, Instant from, Instant to) {
        LocalDate fromDate = LocalDate.ofInstant(from, ZoneOffset.UTC);
        LocalDate toDate = LocalDate.ofInstant(to, ZoneOffset.UTC);

        List<ServiceMetricsResponse> rows = dailyMetrics
                .findByServiceIdAndMetricDateBetweenOrderByMetricDateAsc(serviceId, fromDate, toDate)
                .stream()
                .map(ServiceMetricsResponse::fromEntity)
                .toList();
        return rows.isEmpty() ? buildDailyFromJobs(serviceId, from, to) : rows;
    }

    private List<ServiceMetricsResponse> buildHourlyFromJobs(UUID serviceId, Instant from, Instant to) {
        List<ServiceMetricsResponse> result = new ArrayList<>();
        Instant cursor = from.truncatedTo(ChronoUnit.HOURS);
        while (cursor.isBefore(to)) {
            Instant bucketEnd = cursor.plus(1, ChronoUnit.HOURS);
            var matches = metricsAggregation.aggregateByService(cursor, bucketEnd).stream()
                    .filter(a -> serviceId.equals(a.serviceId()))
                    .toList();
            if (!matches.isEmpty()) {
                ServiceMetricsAggregation agg = matches.get(0);
                long total = agg.totalJobs();
                double rate = total == 0 ? 0.0 : (double) agg.successCount() / total;
                result.add(
                        new ServiceMetricsResponse(
                                LocalDate.ofInstant(cursor, ZoneOffset.UTC),
                                total,
                                agg.successCount(),
                                agg.failureCount(),
                                rate,
                                agg.p50Ms(),
                                agg.p95Ms(),
                                agg.p99Ms(),
                                agg.avgMs(),
                                cursor));
            }
            cursor = bucketEnd;
        }
        return result;
    }

    private List<ServiceMetricsResponse> buildDailyFromJobs(UUID serviceId, Instant from, Instant to) {
        List<ServiceMetricsResponse> result = new ArrayList<>();
        Instant cursor = from.truncatedTo(ChronoUnit.DAYS);
        while (cursor.isBefore(to)) {
            Instant bucketEnd = cursor.plus(1, ChronoUnit.DAYS);
            var matches = metricsAggregation.aggregateByService(cursor, bucketEnd).stream()
                    .filter(a -> serviceId.equals(a.serviceId()))
                    .toList();
            if (!matches.isEmpty()) {
                ServiceMetricsAggregation agg = matches.get(0);
                long total = agg.totalJobs();
                double rate = total == 0 ? 0.0 : (double) agg.successCount() / total;
                result.add(
                        new ServiceMetricsResponse(
                                LocalDate.ofInstant(cursor, ZoneOffset.UTC),
                                total,
                                agg.successCount(),
                                agg.failureCount(),
                                rate,
                                agg.p50Ms(),
                                agg.p95Ms(),
                                agg.p99Ms(),
                                agg.avgMs(),
                                null));
            }
            cursor = bucketEnd;
        }
        return result;
    }

    private LocalDate weekBucket(LocalDate d) {
        return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private LocalDate monthBucket(LocalDate d) {
        return d.withDayOfMonth(1);
    }

    private List<ServiceMetricsResponse> rollup(
            List<ServiceMetricsResponse> daily, Function<LocalDate, LocalDate> bucketFn) {
        if (daily.isEmpty())
            return List.of();

        Map<LocalDate, List<ServiceMetricsResponse>> groups = daily.stream()
                .collect(
                        Collectors.groupingBy(item -> bucketFn.apply(item.date()), TreeMap::new, Collectors.toList()));

        List<ServiceMetricsResponse> result = new ArrayList<>(groups.size());
        for (var entry : groups.entrySet()) {
            result.add(aggregate(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    private ServiceMetricsResponse aggregate(LocalDate bucket, List<ServiceMetricsResponse> items) {
        long total = 0L, success = 0L, failure = 0L;
        long p50Sum = 0L, p95Sum = 0L, p99Sum = 0L, avgSum = 0L;
        int p50Cnt = 0, p95Cnt = 0, p99Cnt = 0, avgCnt = 0;

        for (var item : items) {
            total += item.totalJobs();
            success += item.successCount();
            failure += item.failureCount();
            if (item.p50Ms() != null) {
                p50Sum += item.p50Ms();
                p50Cnt++;
            }
            if (item.p95Ms() != null) {
                p95Sum += item.p95Ms();
                p95Cnt++;
            }
            if (item.p99Ms() != null) {
                p99Sum += item.p99Ms();
                p99Cnt++;
            }
            if (item.avgMs() != null) {
                avgSum += item.avgMs();
                avgCnt++;
            }
        }

        return ServiceMetricsResponse.rollup(
                bucket,
                total,
                success,
                failure,
                p50Cnt == 0 ? null : (int) (p50Sum / p50Cnt),
                p95Cnt == 0 ? null : (int) (p95Sum / p95Cnt),
                p99Cnt == 0 ? null : (int) (p99Sum / p99Cnt),
                avgCnt == 0 ? null : (int) (avgSum / avgCnt));
    }

    private ServiceMetricsSummary summarize(List<ServiceMetricsResponse> items) {
        if (items.isEmpty())
            return ServiceMetricsSummary.empty();

        long total = 0L, success = 0L, failure = 0L;
        long p50Sum = 0L, p95Sum = 0L, p99Sum = 0L, avgSum = 0L;
        int p50Cnt = 0, p95Cnt = 0, p99Cnt = 0, avgCnt = 0;
        List<Long> sparkTotal = new ArrayList<>(items.size());
        List<Double> sparkRate = new ArrayList<>(items.size());

        for (var item : items) {
            total += item.totalJobs();
            success += item.successCount();
            failure += item.failureCount();
            if (item.p50Ms() != null) {
                p50Sum += item.p50Ms();
                p50Cnt++;
            }
            if (item.p95Ms() != null) {
                p95Sum += item.p95Ms();
                p95Cnt++;
            }
            if (item.p99Ms() != null) {
                p99Sum += item.p99Ms();
                p99Cnt++;
            }
            if (item.avgMs() != null) {
                avgSum += item.avgMs();
                avgCnt++;
            }
            sparkTotal.add(item.totalJobs());
            sparkRate.add(item.successRate());
        }

        double avgRate = total == 0L ? 0.0 : (double) success / total;

        return new ServiceMetricsSummary(
                total,
                success,
                failure,
                avgRate,
                p50Cnt == 0 ? null : (int) (p50Sum / p50Cnt),
                p95Cnt == 0 ? null : (int) (p95Sum / p95Cnt),
                p99Cnt == 0 ? null : (int) (p99Sum / p99Cnt),
                avgCnt == 0 ? null : (int) (avgSum / avgCnt),
                sparkTotal,
                sparkRate);
    }

    private ServiceMetricsComparison compare(
            ServiceMetricsSummary current, ServiceMetricsSummary previous) {
        if (previous == null || previous.totalJobs() == 0L)
            return ServiceMetricsComparison.empty();

        Double throughputDelta = pctDelta(current.totalJobs(), previous.totalJobs());
        Double successDelta = pctDelta(current.avgSuccessRate(), previous.avgSuccessRate());
        Double p95Delta = pctDelta(current.avgP95Ms(), previous.avgP95Ms());
        return new ServiceMetricsComparison(throughputDelta, successDelta, p95Delta);
    }

    private Double pctDelta(double current, double previous) {
        if (previous == 0.0)
            return current == 0.0 ? 0.0 : null;
        return (current - previous) / previous * 100.0;
    }

    private Double pctDelta(Integer current, Integer previous) {
        if (current == null || previous == null)
            return null;
        return pctDelta((double) current, (double) previous);
    }

    private void requireServiceExists(UUID environmentId, UUID serviceId) {
        services
                .findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
    }
}