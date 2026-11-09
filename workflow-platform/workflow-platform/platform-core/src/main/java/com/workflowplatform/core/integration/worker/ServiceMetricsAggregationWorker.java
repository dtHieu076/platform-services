package com.workflowplatform.core.integration.worker;

import com.workflowplatform.core.integration.entity.ServiceMetricsDailyEntity;
import com.workflowplatform.core.integration.entity.ServiceMetricsHourlyEntity;
import com.workflowplatform.core.integration.integration.port.ServiceMetricsAggregationPort;
import com.workflowplatform.core.integration.integration.port.ServiceMetricsAggregationPort.ServiceMetricsAggregation;
import com.workflowplatform.core.integration.repository.ServiceMetricsDailyRepository;
import com.workflowplatform.core.integration.repository.ServiceMetricsHourlyRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceMetricsAggregationWorker {

  private final ServiceMetricsAggregationPort aggregation;
  private final ServiceMetricsDailyRepository dailyMetrics;
  private final ServiceMetricsHourlyRepository hourlyMetrics;
  private final ClockPort clock;

  /** Số giờ backfill khi startup nếu bảng hourly trống. */
  @Value("${platform.integration.metrics.hourly-backfill-hours:48}")
  private int backfillHours;

  // ============================================================
  // DAILY
  // ============================================================

  @Scheduled(cron = "${platform.integration.metrics.aggregation-cron:0 0 2 * * *}")
  @Transactional
  public void aggregateYesterday() {
    runFor(LocalDate.now(ZoneOffset.UTC).minusDays(1));
  }

  @Transactional
  public void runFor(LocalDate date) {
    Instant from = date.atStartOfDay(ZoneOffset.UTC).toInstant();
    Instant to = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

    List<ServiceMetricsAggregation> rows = aggregation.aggregateByService(from, to);
    Instant now = clock.now();
    int written = 0;

    for (ServiceMetricsAggregation agg : rows) {
      ServiceMetricsDailyEntity entity =
          dailyMetrics
              .findByServiceIdAndMetricDate(agg.serviceId(), date)
              .orElseGet(() -> ServiceMetricsDailyEntity.createNew(agg.serviceId(), date, now));

      entity.apply(
          agg.totalJobs(),
          agg.successCount(),
          agg.failureCount(),
          agg.p50Ms(),
          agg.p95Ms(),
          agg.p99Ms(),
          agg.avgMs(),
          now);

      dailyMetrics.save(entity);
      written++;
    }

    log.info("service_metrics_aggregated_daily date={} services={}", date, written);
  }

  // ============================================================
  // HOURLY — MỚI
  // ============================================================

  /**
   * Chạy mỗi giờ tại phút thứ 5, aggregate bucket giờ vừa kết thúc.
   *
   * <p>VD: cron chạy lúc 15:05 → aggregate bucket [14:00, 15:00).
   */
  @Scheduled(cron = "${platform.integration.metrics.hourly-aggregation-cron:0 5 * * * *}")
  @Transactional
  public void aggregatePreviousHour() {
    Instant now = clock.now();
    Instant hourStart = now.truncatedTo(ChronoUnit.HOURS).minus(1, ChronoUnit.HOURS);
    runHourlyFor(hourStart);
  }

  /**
   * Backfill khi startup — nếu bảng hourly rỗng (deploy lần đầu hoặc vừa bật feature), aggregate N
   * giờ gần nhất để FE có data ngay mà không phải đợi cron.
   */
  @EventListener(ApplicationReadyEvent.class)
  @Transactional
  public void backfillHourlyOnStartup() {
    if (hourlyMetrics.count() > 0) {
      log.debug("service_metrics_hourly_backfill_skipped reason=already_has_data");
      return;
    }

    Instant now = clock.now();
    Instant currentHour = now.truncatedTo(ChronoUnit.HOURS);

    log.info(
        "service_metrics_hourly_backfill_started hours={} endHour={}", backfillHours, currentHour);

    int totalWritten = 0;
    for (int i = backfillHours; i >= 1; i--) {
      Instant bucketStart = currentHour.minus(i, ChronoUnit.HOURS);
      try {
        totalWritten += runHourlyFor(bucketStart);
      } catch (RuntimeException ex) {
        log.warn(
            "service_metrics_hourly_backfill_bucket_failed bucketStart={} error={}",
            bucketStart,
            ex.getMessage());
      }
    }

    log.info("service_metrics_hourly_backfill_completed totalWritten={}", totalWritten);
  }

  /** Aggregate 1 bucket giờ và upsert vào service_metrics_hourly. Trả về số service được ghi. */
  @Transactional
  public int runHourlyFor(Instant bucketStart) {
    Instant bucketEnd = bucketStart.plus(1, ChronoUnit.HOURS);

    List<ServiceMetricsAggregation> rows = aggregation.aggregateByService(bucketStart, bucketEnd);
    Instant now = clock.now();
    int written = 0;

    for (ServiceMetricsAggregation agg : rows) {
      ServiceMetricsHourlyEntity entity =
          hourlyMetrics
              .findByServiceIdAndMetricHour(agg.serviceId(), bucketStart)
              .orElseGet(
                  () -> ServiceMetricsHourlyEntity.createNew(agg.serviceId(), bucketStart, now));

      entity.apply(
          agg.totalJobs(),
          agg.successCount(),
          agg.failureCount(),
          agg.p50Ms(),
          agg.p95Ms(),
          agg.p99Ms(),
          agg.avgMs(),
          now);

      hourlyMetrics.save(entity);
      written++;
    }

    log.info("service_metrics_aggregated_hourly bucketStart={} services={}", bucketStart, written);
    return written;
  }
}
