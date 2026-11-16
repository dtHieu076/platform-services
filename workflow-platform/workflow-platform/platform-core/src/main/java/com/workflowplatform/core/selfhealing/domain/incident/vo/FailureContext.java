package com.workflowplatform.core.selfhealing.domain.incident.vo;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.platform.enums.ChangeEventType;
import com.workflowplatform.core.selfhealing.integration.joblifecycle.JobLifecycleSourcePort;
import com.workflowplatform.core.selfhealing.integration.processinstance.ProcessInstanceStateSourcePort;
import com.workflowplatform.core.selfhealing.integration.statbucket.StatBucketSourcePort;
import com.workflowplatform.core.selfhealing.integration.workersession.WorkerSessionSourcePort;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record FailureContext(
    FailureEntity failure,
    List<JobLifecycleSourcePort.FailedJobSignal> failedJobs,
    List<ChangeSignal> recentChanges,
    StatBucketSourcePort.Baseline baseline,
    List<Precedent> precedents,
    BusinessContext businessContext,
    List<ProcessInstanceStateSourcePort.ActiveElementSnapshot> activeElements,
    List<WorkerSessionSourcePort.WorkerSnapshot> workers,
    Map<String, Object> variablesAtFailure,
    Map<String, Object> lastSuccessVariables,
    Map<Long, ContextPullResult> pulledWorkerContexts,
    Map<Long, Map<String, Object>> jobRecordMetadata,
    List<OpenPerformanceInsight> openPerformanceInsights) {

  public record OpenPerformanceInsight(
      UUID insightId,
      String diagnosisType,
      String suggestedAction,
      Instant createdAt,
      Instant lastSeenAt) {}

  public FailureContext {
    Objects.requireNonNull(failure, "failure");
    failedJobs = failedJobs == null ? List.of() : List.copyOf(failedJobs);
    recentChanges = recentChanges == null ? List.of() : List.copyOf(recentChanges);
    precedents = precedents == null ? List.of() : List.copyOf(precedents);
    activeElements = activeElements == null ? List.of() : List.copyOf(activeElements);
    workers = workers == null ? List.of() : List.copyOf(workers);
    variablesAtFailure = variablesAtFailure == null ? Map.of() : Map.copyOf(variablesAtFailure);
    lastSuccessVariables =
        lastSuccessVariables == null ? Map.of() : Map.copyOf(lastSuccessVariables);
    pulledWorkerContexts =
        pulledWorkerContexts == null ? Map.of() : Map.copyOf(pulledWorkerContexts);
    jobRecordMetadata = jobRecordMetadata == null ? Map.of() : Map.copyOf(jobRecordMetadata);
    openPerformanceInsights =
        openPerformanceInsights == null ? List.of() : List.copyOf(openPerformanceInsights);
  }

  public record ChangeSignal(
      ChangeEventType eventType,
      String targetId,
      String targetType,
      UUID actorId,
      Map<String, Object> diff,
      Instant changedAt) {
    public ChangeSignal {
      diff = diff == null ? Map.of() : Map.copyOf(diff);
    }
  }

  public record Precedent(
      UUID failureId, String diagnosisSummary, String resolution, Instant resolvedAt) {}

  public record BusinessContext(
      String processName, String description, String ownerTeamName, List<String> sensitiveFields) {
    public BusinessContext {
      sensitiveFields = sensitiveFields == null ? List.of() : List.copyOf(sensitiveFields);
    }
  }

  public record ContextPullResult(List<String> logLines, String stackTrace, String errorReason) {
    public ContextPullResult {
      logLines = logLines == null ? List.of() : List.copyOf(logLines);
    }

    public boolean hasData() {
      return (!logLines.isEmpty() || (stackTrace != null && !stackTrace.isBlank()))
          && (errorReason == null || errorReason.isBlank());
    }
  }
}
