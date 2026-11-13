package com.workflowplatform.core.selfhealing.agents.incident.context;

import com.workflowplatform.core.selfhealing.agents.incident.context.evidence.EvidenceExtractorRegistry;
import com.workflowplatform.core.selfhealing.domain.incident.entity.*;
import com.workflowplatform.core.selfhealing.domain.incident.enums.*;
import com.workflowplatform.core.selfhealing.domain.incident.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.incident.vo.Finding;
import com.workflowplatform.core.selfhealing.integration.joblifecycle.JobLifecycleSourcePort;
import com.workflowplatform.core.selfhealing.integration.processinstance.ProcessInstanceStateSourcePort;
import com.workflowplatform.core.selfhealing.integration.statbucket.StatBucketSourcePort;
import com.workflowplatform.core.selfhealing.integration.workersession.WorkerSessionSourcePort;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class FindingAnalyzer {

  private final JobLifecycleSourcePort jobs;
  private final StatBucketSourcePort statBuckets;
  private final ProcessInstanceStateSourcePort instanceStates;
  private final WorkerSessionSourcePort workers;
  private final ChangeEventRepository changeEvents;
  private final FailureRepository failures;
  private final FailureFindingRepository findingsRepo;
  private final EvidenceExtractorRegistry extractors;
  private final TransactionTemplate tx;
  private final ClockPort clock;

  public List<Finding> analyze(FailureEntity failure, Set<EvidenceGroup> groups) {
    try {
      var ctx = loadContext(failure);
      var findings = extractors.run(ctx, groups);
      persist(failure.getId(), findings);
      return findings;
    } catch (RuntimeException ex) {
      return List.of();
    }
  }

  public List<Finding> cheap(FailureEntity failure) {
    return analyze(
        failure,
        Set.of(
            EvidenceGroup.BLAST_RADIUS, EvidenceGroup.RETRY_PATTERN, EvidenceGroup.SILENCE_SIGNAL));
  }

  // --- private ---

  private FailureContext loadContext(FailureEntity failure) {
    Instant detected = failure.getDetectedAt() == null ? clock.now() : failure.getDetectedAt();
    Instant since = detected.minus(Duration.ofHours(1));

    var failedJobs =
        jobs.findFailedSince(failure.getEnvironmentId(), since).stream()
            .filter(j -> matches(j, failure))
            .toList();

    var recentChanges =
        changeEvents.findByChangedAtBetweenOrderByChangedAtAsc(since, clock.now()).stream()
            .filter(e ->
                Objects.equals(
                    e.getDiffSummaryJson().get("environmentId"),
                    failure.getEnvironmentId().toString()))
            .limit(20)
            .map(e ->
                new FailureContext.ChangeSignal(
                    e.getEventType(),
                    e.getTargetId(),
                    e.getTargetType(),
                    e.getActorId(),
                    e.getDiffSummaryJson(),
                    e.getChangedAt()))
            .toList();

    StatBucketSourcePort.Baseline baseline =
        failure.getProcessDefinitionId() == null
                || failure.getElementId() == null
                || failure.getJobType() == null
            ? null
            : statBuckets
                .findLatestBaseline(
                    failure.getProcessDefinitionId(), failure.getElementId(), failure.getJobType())
                .orElse(null);

    var precedents =
        failures
            .findAll(
                (root, cq, cb) ->
                    cb.and(
                        cb.equal(root.get("environmentId"), failure.getEnvironmentId()),
                        cb.equal(root.get("fingerprint"), failure.getFingerprint()),
                        cb.equal(root.get("status"), FailureStatus.RESOLVED)),
                PageRequest.of(0, 3))
            .getContent()
            .stream()
            .map(f ->
                new FailureContext.Precedent(
                    f.getId(),
                    f.getDiagnosis() == null
                        ? null
                        : String.valueOf(f.getDiagnosis().get("rootCause")),
                    f.getDiagnosis() == null
                        ? null
                        : String.valueOf(f.getDiagnosis().get("resolution")),
                    f.getResolvedAt()))
            .toList();

    UUID instanceId =
        failure.getAffectedInstanceIds() == null || failure.getAffectedInstanceIds().isEmpty()
            ? null
            : failure.getAffectedInstanceIds().get(0);
    var active =
        instanceId == null
            ? List.<ProcessInstanceStateSourcePort.ActiveElementSnapshot>of()
            : instanceStates.getActiveElements(instanceId);
    var vars =
        instanceId == null
            ? Map.<String, Object>of()
            : instanceStates.getVariablesAt(instanceId, detected);

    List<WorkerSessionSourcePort.WorkerSnapshot> ws = resolveWorkers(failedJobs);

    return new FailureContext(
        failure,
        failedJobs,
        recentChanges,
        baseline,
        precedents,
        null,
        active,
        ws,
        vars,
        Map.of(),
        Map.of(),
        Map.of());
  }

  private List<WorkerSessionSourcePort.WorkerSnapshot> resolveWorkers(
      List<JobLifecycleSourcePort.FailedJobSignal> failedJobs) {
    Set<String> ids = new HashSet<>();
    // job_records.workerId — skip trong bản gọn này
    List<WorkerSessionSourcePort.WorkerSnapshot> out = new ArrayList<>();
    for (String id : ids) {
      workers.findByWorkerId(id).ifPresent(out::add);
    }
    return out;
  }

  private static boolean matches(JobLifecycleSourcePort.FailedJobSignal j, FailureEntity f) {
    if (f.getElementId() != null && !f.getElementId().equals(j.elementId())) return false;
    if (f.getJobType() != null && !f.getJobType().equals(j.topicName())) return false;
    return true;
  }

  private void persist(UUID failureId, List<Finding> findings) {
    if (findings == null || findings.isEmpty()) return;
    tx.executeWithoutResult(status -> {
      Set<String> existing = new HashSet<>();
      findingsRepo
          .findByFailureIdOrderByCreatedAtAsc(failureId)
          .forEach(f -> existing.add(f.getEvidenceId()));
      Instant now = clock.now();
      for (Finding f : findings) {
        if (existing.contains(f.evidenceId())) continue;
        try {
          findingsRepo.save(
              FailureFindingEntity.create(
                  failureId,
                  f.evidenceId(),
                  f.group(),
                  f.content(),
                  f.dataRef(),
                  f.confidence(),
                  now));
        } catch (RuntimeException ignored) {
        }
      }
    });
  }
}
