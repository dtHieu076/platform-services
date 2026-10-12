package com.workflowplatform.core.integration.worker;

import com.workflowplatform.core.integration.entity.ServiceMetricsDailyEntity;
import com.workflowplatform.core.integration.integration.ServiceMetricsAggregationPort;
import com.workflowplatform.core.integration.integration.ServiceMetricsAggregationPort.ServiceMetricsAggregation;
import com.workflowplatform.core.integration.repository.ServiceMetricsDailyRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceMetricsAggregationWorker {

  private final ServiceMetricsAggregationPort aggregation;
  private final ServiceMetricsDailyRepository metrics;
  private final ClockPort clock;

  /** Aggregate metrics của ngày hôm trước, chạy 02:00 UTC mỗi ngày. */
  @Scheduled(cron = "${platform.integration.metrics.aggregation-cron:0 0 2 * * *}")
  @Transactional
  public void aggregateYesterday() {
    runFor(LocalDate.now(ZoneOffset.UTC).minusDays(1));
  }

  /** Có thể gọi thủ công để backfill. */
  @Transactional
  public void runFor(LocalDate date) {
    Instant from = date.atStartOfDay(ZoneOffset.UTC).toInstant();
    Instant to = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

    List<ServiceMetricsAggregation> rows = aggregation.aggregateByService(from, to);
    Instant now = clock.now();
    int written = 0;

    for (ServiceMetricsAggregation agg : rows) {
      ServiceMetricsDailyEntity entity =
          metrics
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

      metrics.save(entity);
      written++;
    }

    log.info("service_metrics_aggregated date={} services={}", date, written);
  }
}
