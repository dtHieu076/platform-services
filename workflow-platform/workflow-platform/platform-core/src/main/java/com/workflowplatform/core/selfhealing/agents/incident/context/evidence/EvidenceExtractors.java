package com.workflowplatform.core.selfhealing.agents.incident.context.evidence;

import com.workflowplatform.core.selfhealing.domain.incident.enums.EvidenceGroup;
import com.workflowplatform.core.selfhealing.domain.incident.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.incident.vo.Finding;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

public final class EvidenceExtractors {

  private EvidenceExtractors() {}

  @Component
  static class BlastRadiusExtractor implements EvidenceExtractor {

    @Override
    public EvidenceGroup supportedGroup() {
      return EvidenceGroup.BLAST_RADIUS;
    }

    @Override
    public List<Finding> extract(FailureContext ctx) {
      int count = ctx.failure().getAffectedInstanceCount();
      if (count <= 0) return List.of();

      String content =
          "Blast radius: "
              + count
              + " instance(s) affected for job type "
              + ctx.failure().getJobType()
              + " at element "
              + ctx.failure().getElementId();
      return List.of(
          new Finding(
              computeEvidenceId(EvidenceGroup.BLAST_RADIUS, content),
              EvidenceGroup.BLAST_RADIUS,
              content,
              "failure:" + ctx.failure().getId(),
              count > 5 ? 0.9 : 0.6));
    }
  }

  @Component
  static class ChangeCorrelationExtractor implements EvidenceExtractor {

    private static final Duration CORRELATION_WINDOW = Duration.ofMinutes(30);

    @Override
    public EvidenceGroup supportedGroup() {
      return EvidenceGroup.CHANGE_CORRELATION;
    }

    @Override
    public List<Finding> extract(FailureContext ctx) {
      Instant failureTime = ctx.failure().getDetectedAt();
      if (failureTime == null) return List.of();

      List<Finding> out = new ArrayList<>();
      for (FailureContext.ChangeSignal change : ctx.recentChanges()) {
        if (change.changedAt() == null) continue;
        Duration delta = Duration.between(change.changedAt(), failureTime);
        if (delta.isNegative() || delta.compareTo(CORRELATION_WINDOW) > 0) continue;

        String content =
            "Change "
                + change.eventType()
                + " on "
                + change.targetType()
                + ":"
                + change.targetId()
                + " happened "
                + delta.toMinutes()
                + "min before failure";
        out.add(
            new Finding(
                computeEvidenceId(EvidenceGroup.CHANGE_CORRELATION, content),
                EvidenceGroup.CHANGE_CORRELATION,
                content,
                "change:" + change.targetType() + ":" + change.targetId(),
                0.85));
      }
      return out;
    }
  }

  @Component
  static class RetryPatternExtractor implements EvidenceExtractor {

    @Override
    public EvidenceGroup supportedGroup() {
      return EvidenceGroup.RETRY_PATTERN;
    }

    @Override
    public List<Finding> extract(FailureContext ctx) {
      List<Finding> out = new ArrayList<>();
      for (var job : ctx.failedJobs()) {
        int retries = job.retryCount() == null ? 0 : job.retryCount();
        int remaining = job.retryRemaining() == null ? 0 : job.retryRemaining();
        if (retries <= 0) continue;

        String pattern = remaining == 0 ? "exhausted" : "partial";
        String content =
            "Retry pattern=" + pattern + ": retries=" + retries + ", remaining=" + remaining;
        out.add(
            new Finding(
                computeEvidenceId(EvidenceGroup.RETRY_PATTERN, content),
                EvidenceGroup.RETRY_PATTERN,
                content,
                "job:" + job.zeebeJobKey(),
                remaining == 0 ? 0.8 : 0.4));
      }
      return out;
    }
  }

  @Component
  static class SilenceSignalExtractor implements EvidenceExtractor {

    private static final Duration STALE_HEARTBEAT = Duration.ofMinutes(2);

    @Override
    public EvidenceGroup supportedGroup() {
      return EvidenceGroup.SILENCE_SIGNAL;
    }

    @Override
    public List<Finding> extract(FailureContext ctx) {
      if (ctx.workers().isEmpty()) return List.of();
      Instant now = Instant.now();
      List<Finding> out = new ArrayList<>();
      for (var worker : ctx.workers()) {
        if (worker.lastHeartbeat() == null) continue;
        Duration since = Duration.between(worker.lastHeartbeat(), now);
        if (since.compareTo(STALE_HEARTBEAT) < 0) continue;
        String content =
            "Worker " + worker.workerId() + " heartbeat stale for " + since.toSeconds() + "s";
        out.add(
            new Finding(
                computeEvidenceId(EvidenceGroup.SILENCE_SIGNAL, content),
                EvidenceGroup.SILENCE_SIGNAL,
                content,
                "worker:" + worker.workerId(),
                0.7));
      }
      return out;
    }
  }

  @Component
  static class TypeDriftExtractor implements EvidenceExtractor {

    private static final List<String> TYPE_HINTS =
        List.of(
            "classcastexception",
            "numberformatexception",
            "cannot be cast",
            "cannot convert",
            "expected type",
            "type mismatch");

    @Override
    public EvidenceGroup supportedGroup() {
      return EvidenceGroup.TYPE_DRIFT;
    }

    @Override
    public List<Finding> extract(FailureContext ctx) {
      List<Finding> out = new ArrayList<>();
      for (var job : ctx.failedJobs()) {
        String msg = job.errorMessage();
        if (msg == null) continue;
        String lower = msg.toLowerCase(Locale.ROOT);
        if (TYPE_HINTS.stream().noneMatch(lower::contains)) continue;

        out.add(
            new Finding(
                computeEvidenceId(EvidenceGroup.TYPE_DRIFT, msg),
                EvidenceGroup.TYPE_DRIFT,
                "Error indicates type/format drift: " + truncate(msg, 300),
                "job:" + job.zeebeJobKey(),
                0.75));
      }
      return out;
    }

    private static String truncate(String s, int max) {
      return s.length() > max ? s.substring(0, max) : s;
    }
  }
}
