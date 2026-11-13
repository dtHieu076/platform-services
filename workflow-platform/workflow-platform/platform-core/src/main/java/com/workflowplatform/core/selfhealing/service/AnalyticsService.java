package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.AnalyticsContracts.AnalyticsOverviewResponse;
import com.workflowplatform.core.selfhealing.api.dto.AnalyticsContracts.LlmUsagePointResponse;
import com.workflowplatform.core.selfhealing.api.dto.AnalyticsContracts.MttrPointResponse;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.domain.platform.enums.LlmCallOutcome;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.repository.LlmCallLogRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

  private final FailureRepository failures;
  private final LlmCallLogRepository llmLogs;
  private final ClockPort clock;

  public AnalyticsOverviewResponse overview(UUID environmentId) {
    long total =
        failures.countByEnvironmentIdAndStatusIn(environmentId, List.of(FailureStatus.values()));
    long resolved = failures.countByEnvironmentIdAndStatus(environmentId, FailureStatus.RESOLVED);
    long escalated = failures.countByEnvironmentIdAndStatus(environmentId, FailureStatus.ESCALATED);

    List<FailureEntity> resolvedList =
        failures.findByStatusIn(List.of(FailureStatus.RESOLVED)).stream()
            .filter(f -> environmentId.equals(f.getEnvironmentId()))
            .toList();

    double avgMttrSeconds = 0.0;
    int count = 0;
    for (FailureEntity f : resolvedList) {
      if (f.getDetectedAt() == null || f.getResolvedAt() == null) continue;
      avgMttrSeconds += Duration.between(f.getDetectedAt(), f.getResolvedAt()).getSeconds();
      count++;
    }
    if (count > 0) avgMttrSeconds /= count;

    double autoFix = total > 0 ? (double) resolved / total : 0.0;

    Instant since = clock.now().minus(Duration.ofDays(30));
    long llmCalls = llmLogs.countByOccurredAtAfter(since);
    long llmInvalid =
        llmLogs.countByOutcomeAndOccurredAtAfter(LlmCallOutcome.SCHEMA_INVALID, since)
            + llmLogs.countByOutcomeAndOccurredAtAfter(LlmCallOutcome.EVIDENCE_INVALID, since);

    return new AnalyticsOverviewResponse(
        total,
        resolved,
        escalated,
        autoFix,
        avgMttrSeconds,
        llmCalls,
        llmInvalid,
        buildMttrTrend(resolvedList),
        buildLlmTrend(environmentId, since));
  }

  private List<MttrPointResponse> buildMttrTrend(List<FailureEntity> resolved) {
    if (resolved.isEmpty()) return List.of();
    java.util.Map<Instant, long[]> buckets = new java.util.TreeMap<>();
    for (FailureEntity f : resolved) {
      if (f.getResolvedAt() == null || f.getDetectedAt() == null) continue;
      Instant bucket = f.getResolvedAt().truncatedTo(ChronoUnit.DAYS);
      long secs = Duration.between(f.getDetectedAt(), f.getResolvedAt()).getSeconds();
      buckets.computeIfAbsent(bucket, k -> new long[2]);
      buckets.get(bucket)[0] += secs;
      buckets.get(bucket)[1]++;
    }
    List<MttrPointResponse> out = new ArrayList<>();
    buckets.forEach((b, v) -> {
      double avg = v[1] == 0 ? 0.0 : (double) v[0] / v[1];
      out.add(new MttrPointResponse(b, avg, v[1]));
    });
    return out;
  }

  private List<LlmUsagePointResponse> buildLlmTrend(UUID environmentId, Instant since) {
    try {
      List<Object[]> rows = llmLogs.dailyTrend(since, environmentId);
      List<LlmUsagePointResponse> out = new ArrayList<>();
      for (Object[] row : rows) {
        if (row.length < 3 || row[0] == null) continue;
        Instant bucket = toInstant(row[0]);
        long calls = toLong(row[1]);
        long invalid = toLong(row[2]);
        out.add(new LlmUsagePointResponse(bucket, calls, invalid));
      }
      return out;
    } catch (RuntimeException ex) {
      return List.of();
    }
  }

  private static Instant toInstant(Object v) {
    if (v instanceof java.sql.Timestamp ts) return ts.toInstant();
    if (v instanceof java.time.OffsetDateTime odt) return odt.toInstant();
    if (v instanceof java.time.LocalDateTime ldt) {
      return ldt.toInstant(java.time.ZoneOffset.UTC);
    }
    if (v instanceof Instant i) return i;
    return null;
  }

  private static long toLong(Object v) {
    return v instanceof Number n ? n.longValue() : 0L;
  }
}
