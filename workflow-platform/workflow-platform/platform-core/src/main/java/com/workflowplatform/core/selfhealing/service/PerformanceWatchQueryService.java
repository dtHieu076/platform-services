package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.agents.performance.config.PerformanceWatchProperties;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceWatchRunEntity;
import com.workflowplatform.core.selfhealing.domain.performance.enums.ElementWatchStatus;
import com.workflowplatform.core.selfhealing.domain.performance.enums.PerformanceInsightStatus;
import com.workflowplatform.core.selfhealing.domain.performance.vo.SystemWatchHealth;
import com.workflowplatform.core.selfhealing.domain.performance.vo.WatchElementStatus;
import com.workflowplatform.core.selfhealing.repository.PerformanceInsightRepository;
import com.workflowplatform.core.selfhealing.repository.PerformanceWatchRunRepository;
import com.workflowplatform.core.selfhealing.repository.StatBucketRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Query service cho watchlist + health — 3 nguồn:
 *
 * <ol>
 *   <li>stat_buckets (aggregate per element)
 *   <li>performance_insight (active insight)
 *   <li>performance_watch_runs (last run)
 * </ol>
 *
 * Chạy độc lập với watch cycle — không block detection.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PerformanceWatchQueryService {

  private final StatBucketRepository statBuckets;
  private final PerformanceInsightRepository insights;
  private final PerformanceWatchRunRepository runs;
  private final PerformanceWatchProperties properties;
  private final ClockPort clock;

  // ============================================================
  // WATCHLIST
  // ============================================================

  @Transactional(readOnly = true)
  public List<WatchElementStatus> listWatchElements(UUID environmentId) {
    // 1. Aggregate stat_buckets per (pd, element, jobType)
    var buckets = statBuckets.aggregateWatchedElements(environmentId);
    if (buckets.isEmpty()) return List.of();

    // 2. Active insights theo element (batch, tránh N+1)
    Map<String, PerformanceInsightEntity> activeByKey = loadActiveInsights(environmentId);

    // 3. Map kết quả
    int minBuckets = properties.getLearningMinBuckets();
    int minHours = properties.getLearningMinHours();
    Duration staleAfter = Duration.ofHours(properties.getStaleAfterHours());
    Instant now = clock.now();

    List<WatchElementStatus> out = new ArrayList<>(buckets.size());
    for (var row : buckets) {
      UUID pdId = (UUID) row[0];
      String processKey = (String) row[1];
      String processName = (String) row[2];
      String elementId = (String) row[3];
      String elementName = (String) row[4];
      String jobType = (String) row[5];
      long count = ((Number) row[6]).longValue();
      Instant first = toInstant(row[7]);
      Instant last = toInstant(row[8]);

      String key = elementKey(pdId, elementId, jobType);
      PerformanceInsightEntity active = activeByKey.get(key);

      ElementWatchStatus status =
          classify(count, first, last, active, now, minBuckets, minHours, staleAfter);

      long bucketsToReady =
          status == ElementWatchStatus.LEARNING ? Math.max(0, minBuckets - count) : 0;
      long hoursToReady = 0;
      if (status == ElementWatchStatus.LEARNING && first != null) {
        hoursToReady = Math.max(0, minHours - Duration.between(first, now).toHours());
      }

      out.add(
          new WatchElementStatus(
              pdId,
              processKey,
              processName,
              elementId,
              elementName,
              jobType,
              status,
              count,
              first,
              last,
              active == null ? null : active.getId(),
              active == null
                  ? null
                  : active.getLastSeenAt() != null ? active.getLastSeenAt() : active.getCreatedAt(),
              hoursToReady,
              bucketsToReady));
    }

    // Sort: ANOMALY → LEARNING → STALE → OK; trong mỗi nhóm theo tên element
    out.sort(
        Comparator.comparingInt((WatchElementStatus s) -> statusPriority(s.status()))
            .thenComparing(WatchElementStatus::processName, Comparator.nullsLast(String::compareTo))
            .thenComparing(WatchElementStatus::elementId, Comparator.nullsLast(String::compareTo)));
    return out;
  }

  // ============================================================
  // HEALTH
  // ============================================================

  @Transactional(readOnly = true)
  public SystemWatchHealth health(UUID environmentId) {
    var lastRun = runs.findFirstByOrderByStartedAtDesc().orElse(null);
    var elements = listWatchElements(environmentId);

    long tracked = elements.size();
    long ready =
        elements.stream()
            .filter(e ->
                e.status() == ElementWatchStatus.OK || e.status() == ElementWatchStatus.ANOMALY)
            .count();
    long learning =
        elements.stream().filter(e -> e.status() == ElementWatchStatus.LEARNING).count();
    long stale = elements.stream().filter(e -> e.status() == ElementWatchStatus.STALE).count();
    long anomalies =
        elements.stream().filter(e -> e.status() == ElementWatchStatus.ANOMALY).count();

    Duration interval = Duration.ofMillis(properties.getWatchIntervalMs());
    Instant now = clock.now();

    SystemWatchHealth.RunStatus status;
    Instant lastRunAt = null, nextRunAt = null;
    int lastScanned = 0, lastCreated = 0;
    int lastFailed = 0;
    String lastError = null;

    if (lastRun == null) {
      status = SystemWatchHealth.RunStatus.NEVER_RAN;
    } else {
      lastRunAt = lastRun.getStartedAt();
      nextRunAt = lastRunAt.plus(interval);
      lastScanned = lastRun.getElementsScanned();
      lastCreated = lastRun.getInsightsCreated();
      lastFailed = lastRun.getElementsFailed();
      lastError = lastRun.getErrorMessage();

      if (lastRun.getStatus() == PerformanceWatchRunEntity.Status.FAILED) {
        status = SystemWatchHealth.RunStatus.ERROR;
      } else if (Duration.between(lastRunAt, now).compareTo(interval.multipliedBy(2)) > 0) {
        status = SystemWatchHealth.RunStatus.STALE;
      } else {
        status = SystemWatchHealth.RunStatus.HEALTHY;
      }
    }

    return new SystemWatchHealth(
        lastRunAt,
        nextRunAt,
        status,
        tracked,
        ready,
        learning,
        stale,
        anomalies,
        lastScanned,
        lastCreated,
        lastFailed,
        lastError);
  }

  // ============================================================
  // Helpers
  // ============================================================

  private Map<String, PerformanceInsightEntity> loadActiveInsights(UUID envId) {
    return insights
        .findActiveInEnv(
            envId, List.of(PerformanceInsightStatus.NEW, PerformanceInsightStatus.ACKNOWLEDGED))
        .stream()
        .collect(
            Collectors.toMap(
                i -> elementKey(null, i.getElementId(), null), Function.identity(), (a, b) -> a));
  }

  private static ElementWatchStatus classify(
      long count,
      Instant first,
      Instant last,
      PerformanceInsightEntity active,
      Instant now,
      int minBuckets,
      int minHours,
      Duration staleAfter) {
    if (active != null) return ElementWatchStatus.ANOMALY;
    if (last != null && Duration.between(last, now).compareTo(staleAfter) > 0) {
      return ElementWatchStatus.STALE;
    }
    // count < minBuckets: chưa đủ dữ liệu để tự tin, kể cả khi first rất cũ
    if (count < minBuckets) return ElementWatchStatus.LEARNING;
    // count đủ nhưng chưa đủ thời gian → vẫn learning
    if (first == null) return ElementWatchStatus.LEARNING;
    if (Duration.between(first, now).toHours() < minHours) {
      return ElementWatchStatus.LEARNING;
    }
    return ElementWatchStatus.OK;
  }

  private static int statusPriority(ElementWatchStatus s) {
    return switch (s) {
      case ANOMALY -> 0;
      case LEARNING -> 1;
      case STALE -> 2;
      case OK -> 3;
    };
  }

  private static String elementKey(UUID pdId, String elementId, String jobType) {
    return (pdId == null ? "*" : pdId.toString())
        + "|"
        + (elementId == null ? "*" : elementId)
        + "|"
        + (jobType == null ? "*" : jobType);
  }

  private static Instant toInstant(Object o) {
    if (o instanceof java.sql.Timestamp ts) return ts.toInstant();
    if (o instanceof java.time.OffsetDateTime odt) return odt.toInstant();
    if (o instanceof Instant i) return i;
    return null;
  }
}
