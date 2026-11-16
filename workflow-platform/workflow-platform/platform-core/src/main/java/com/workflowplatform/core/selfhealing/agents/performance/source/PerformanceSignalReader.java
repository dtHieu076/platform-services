package com.workflowplatform.core.selfhealing.agents.performance.source;

import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import com.workflowplatform.core.selfhealing.domain.platform.entity.StatBucketEntity;
import com.workflowplatform.core.selfhealing.repository.JobRecordRepository;
import com.workflowplatform.core.selfhealing.repository.StatBucketRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PerformanceSignalReader {

  private final StatBucketRepository statBuckets;
  private final JobRecordRepository jobRecords;

  public Map<SignalSnapshot.Signal, Double> readCurrent(
      UUID processDefinitionId, String elementId, String jobType, Instant from, Instant to) {
    Map<SignalSnapshot.Signal, Double> values = new EnumMap<>(SignalSnapshot.Signal.class);

    Instant fromEarliest = from.minus(Duration.ofMinutes(60));
    List<StatBucketEntity> buckets =
        statBuckets.findOverlappingCompleteBuckets(
            processDefinitionId, elementId, jobType, to, fromEarliest);

    Double p95 = weightedAverage(buckets, StatBucketEntity::getP95Ms);
    Double p99 = weightedAverage(buckets, StatBucketEntity::getP99Ms);
    if (p95 != null) values.put(SignalSnapshot.Signal.LATENCY_P95, p95);
    if (p99 != null) values.put(SignalSnapshot.Signal.LATENCY_P99, p99);

    Long completed = jobRecords.countCompletedByElementAndWindow(elementId, from, to);
    if (completed != null) values.put(SignalSnapshot.Signal.THROUGHPUT, completed.doubleValue());

    Long total = jobRecords.countTotalByElementAndWindow(elementId, from, to);
    Long retried = jobRecords.countRetriedByElementAndWindow(elementId, from, to);
    if (total != null && total > 0 && retried != null) {
      values.put(SignalSnapshot.Signal.RETRY_RATE, (double) retried / total);
    }

    Double activation = jobRecords.meanActivationLatencyMillis(elementId, from, to);
    if (activation != null) values.put(SignalSnapshot.Signal.ACTIVATION_LATENCY, activation);

    return values;
  }

  public Map<SignalSnapshot.Signal, Double> readBaselineMean(
      UUID processDefinitionId, String elementId, String jobType, Instant from, Instant to) {
    Map<SignalSnapshot.Signal, Double> means = new EnumMap<>(SignalSnapshot.Signal.class);

    Instant fromEarliest = from.minus(Duration.ofMinutes(60));
    List<StatBucketEntity> buckets =
        statBuckets.findOverlappingCompleteBuckets(
            processDefinitionId, elementId, jobType, to, fromEarliest);

    meanStd(buckets, StatBucketEntity::getP95Ms)
        .ifPresent(ms -> means.put(SignalSnapshot.Signal.LATENCY_P95, ms.mean()));
    meanStd(buckets, StatBucketEntity::getP99Ms)
        .ifPresent(ms -> means.put(SignalSnapshot.Signal.LATENCY_P99, ms.mean()));
    meanStd(buckets, StatBucketEntity::getTotalJobs)
        .ifPresent(ms -> means.put(SignalSnapshot.Signal.THROUGHPUT, ms.mean()));
    return means;
  }

  public Map<SignalSnapshot.Signal, Double> readBaselineStd(
      UUID processDefinitionId, String elementId, String jobType, Instant from, Instant to) {
    Map<SignalSnapshot.Signal, Double> stds = new EnumMap<>(SignalSnapshot.Signal.class);
    Instant fromEarliest = from.minus(Duration.ofMinutes(60));
    List<StatBucketEntity> buckets =
        statBuckets.findOverlappingCompleteBuckets(
            processDefinitionId, elementId, jobType, to, fromEarliest);
    meanStd(buckets, StatBucketEntity::getP95Ms)
        .ifPresent(ms -> stds.put(SignalSnapshot.Signal.LATENCY_P95, ms.std()));
    meanStd(buckets, StatBucketEntity::getP99Ms)
        .ifPresent(ms -> stds.put(SignalSnapshot.Signal.LATENCY_P99, ms.std()));
    meanStd(buckets, StatBucketEntity::getTotalJobs)
        .ifPresent(ms -> stds.put(SignalSnapshot.Signal.THROUGHPUT, ms.std()));
    return stds;
  }

  public Map<SignalSnapshot.Signal, Double> readWindow(
      UUID processDefinitionId, String elementId, String jobType, Instant from, Instant to) {
    return readCurrent(processDefinitionId, elementId, jobType, from, to);
  }

  private static Double weightedAverage(
      List<StatBucketEntity> buckets, Function<StatBucketEntity, Number> getter) {
    double sumWeighted = 0.0;
    double sumWeights = 0.0;
    for (StatBucketEntity b : buckets) {
      Number v = getter.apply(b);
      if (v == null) continue;
      double w = Math.max(1.0, b.getTotalJobs());
      sumWeighted += v.doubleValue() * w;
      sumWeights += w;
    }
    return sumWeights > 0 ? sumWeighted / sumWeights : null;
  }

  private record MeanStd(double mean, double std) {}

  private static Optional<MeanStd> meanStd(
      List<StatBucketEntity> buckets, Function<StatBucketEntity, Number> getter) {
    List<Double> values =
        buckets.stream().map(getter).filter(v -> v != null).map(Number::doubleValue).toList();
    if (values.size() < 2) return Optional.empty();
    double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    double var =
        values.stream().mapToDouble(v -> (v - mean) * (v - mean)).sum() / (values.size() - 1);
    return Optional.of(new MeanStd(mean, Math.sqrt(var)));
  }
}
