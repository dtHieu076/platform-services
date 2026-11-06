package com.workflowplatform.core.selfhealing.pipeline.recording.statbucket;

import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.selfhealing.domain.entity.StatBucketEntity;
import com.workflowplatform.core.selfhealing.repository.StatBucketRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/* Ghi thống kê hiệu năng job (p50/p95/p99) theo giờ cho từng (processDefinition, element, jobType). */
@Slf4j
@Component
@RequiredArgsConstructor
public class StatBucketRecorder {

  private static final int BUCKET_MINUTES = 60;

  private final JobProjectionRepository jobs;
  private final StatBucketRepository buckets;
  private final ClockPort clock;

  @Value("${platform.selfhealing.recorder.stat.backfill-hours:24}")
  private int backfillHours;

  @Value("${platform.selfhealing.recorder.stat.enabled:true}")
  private boolean enabled;

  @Scheduled(cron = "${platform.selfhealing.recorder.stat.aggregation-cron:0 5 * * * *}")
  @Transactional
  public void aggregatePreviousHour() {
    Instant bucketEnd = clock.now().truncatedTo(ChronoUnit.HOURS);
    Instant bucketStart = bucketEnd.minusSeconds(BUCKET_MINUTES * 60L);
    aggregateBucket(bucketStart, bucketEnd);
  }

  @EventListener(ApplicationReadyEvent.class)
  @Order(50)
  public void onReady() {
    if (!enabled) return;
    if (buckets.count() > 0) {
      log.debug("stat_bucket_backfill_skipped reason=already_has_data");
      return;
    }
    log.info("stat_bucket_backfill_started hours={}", backfillHours);
    Instant currentHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
    int totalWritten = 0;
    for (int i = backfillHours; i >= 1; i--) {
      Instant from = currentHour.minus(Duration.ofHours(i));
      Instant to = from.plus(Duration.ofHours(1));
      try {
        aggregateBucket(from, to);
        totalWritten++;
      } catch (RuntimeException ex) {
        log.warn("stat_bucket_backfill_bucket_failed from={} error={}", from, ex.getMessage());
      }
    }
    log.info("stat_bucket_backfill_completed buckets={}", totalWritten);
  }

  private void aggregateBucket(Instant from, Instant to) {
    List<Object[]> rows = jobs.aggregateByProcessElementTopic(from, to);
    if (rows == null || rows.isEmpty()) {
      log.debug("stat_bucket_no_data from={} to={}", from, to);
      return;
    }
    Instant now = clock.now();
    int written = 0;
    for (Object[] row : rows) {
      try {
        UUID processDefinitionId = (UUID) row[0];
        String elementId = (String) row[1];
        String jobType = (String) row[2];
        long total = toLong(row[3]);
        long failed = toLong(row[4]);
        Integer p50 = toInt(row[5]);
        Integer p95 = toInt(row[6]);
        Integer p99 = toInt(row[7]);
        Integer avg = toInt(row[8]);
        if (processDefinitionId == null || elementId == null || jobType == null) continue;

        StatBucketEntity entity =
            buckets
                .findByProcessDefinitionIdAndElementIdAndJobTypeAndBucketStartAndBucketDurationMinutes(
                    processDefinitionId, elementId, jobType, from, BUCKET_MINUTES)
                .orElseGet(() ->
                    StatBucketEntity.create(
                        processDefinitionId, elementId, jobType, from, BUCKET_MINUTES, now));
        entity.apply(total, failed, p50, p95, p99, avg, now);
        buckets.save(entity);
        written++;
      } catch (RuntimeException ex) {
        log.warn("stat_bucket_row_failed error={}", ex.getMessage());
      }
    }
    log.info("stat_bucket_aggregated from={} to={} written={}", from, to, written);
  }

  private static long toLong(Object v) {
    return v instanceof Number n ? n.longValue() : 0L;
  }

  private static Integer toInt(Object v) {
    return v instanceof Number n ? n.intValue() : null;
  }
}
