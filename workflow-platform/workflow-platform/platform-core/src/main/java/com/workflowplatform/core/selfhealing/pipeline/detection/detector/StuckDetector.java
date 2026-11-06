package com.workflowplatform.core.selfhealing.pipeline.detection.detector;

import com.workflowplatform.core.job.entity.JobProjectionEntity;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.selfhealing.domain.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.vo.DetectionSignal;
import com.workflowplatform.core.selfhealing.integration.statbucket.StatBucketSourcePort;
import com.workflowplatform.core.selfhealing.pipeline.detection.SignalDetector;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StuckDetector implements SignalDetector {

  private final JobProjectionRepository jobs;
  private final StatBucketSourcePort statBuckets;
  private final ClockPort clock;

  @Value("${platform.selfhealing.stuck.baseline-factor:3.0}")
  private double baselineFactor;

  @Value("${platform.selfhealing.stuck.min-buckets:3}")
  private int minBuckets;

  @Value("${platform.selfhealing.stuck.enabled:false}")
  private boolean enabled;

  @Override
  public FailureType type() {
    return FailureType.STUCK;
  }

  @Override
  public List<DetectionSignal> detect(UUID environmentId, Instant since) {
    if (!enabled || environmentId == null) return List.of();

    Specification<JobProjectionEntity> spec =
        (root, cq, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                root.get("status").in("pending", "locked"));

    List<JobProjectionEntity> active = jobs.findAll(spec);
    Instant now = clock.now();
    List<DetectionSignal> signals = new ArrayList<>();

    for (JobProjectionEntity job : active) {
      Instant reference = job.getActivatedAt() != null ? job.getActivatedAt() : job.getCreatedAt();
      if (reference == null || reference.isBefore(since)) continue;
      if (job.getProcessDefinitionId() == null
          || job.getElementId() == null
          || job.getTopicName() == null) {
        continue;
      }

      var baselineOpt =
          statBuckets.findLatestBaseline(
              job.getProcessDefinitionId(), job.getElementId(), job.getTopicName());
      if (baselineOpt.isEmpty() || baselineOpt.get().p95Ms() == null) continue;

      long buckets =
          statBuckets.countBuckets(
              job.getProcessDefinitionId(), job.getElementId(), job.getTopicName());
      if (buckets < minBuckets) continue;

      long thresholdMs = (long) (baselineOpt.get().p95Ms() * baselineFactor);
      long elapsedMs = Duration.between(reference, now).toMillis();
      if (elapsedMs <= thresholdMs) continue;

      signals.add(
          new DetectionSignal(
              FailureType.STUCK,
              environmentId,
              job.getProcessInstanceId(),
              job.getProcessDefinitionId(),
              null,
              job.getElementId(),
              job.getTopicName(),
              "Element stuck for "
                  + elapsedMs
                  + "ms (baseline p95="
                  + baselineOpt.get().p95Ms()
                  + "ms)",
              "STUCK_TIMEOUT",
              FailureSeverity.HIGH,
              null,
              Map.of(
                  "jobKey", job.getZeebeKey(),
                  "elapsedMs", elapsedMs,
                  "baselineP95Ms", baselineOpt.get().p95Ms(),
                  "referenceAt", reference.toString()),
              reference));
    }
    return signals;
  }
}
