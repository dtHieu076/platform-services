package com.workflowplatform.core.selfhealing.agents.incident.detector;

import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.job.entity.JobProjectionEntity;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.incident.vo.DetectionSignal;
import com.workflowplatform.core.selfhealing.domain.platform.entity.JobRecordEntity;
import com.workflowplatform.core.selfhealing.integration.joblifecycle.JobLifecycleSourcePort;
import com.workflowplatform.core.selfhealing.integration.joblifecycle.JobLifecycleSourcePort.FailedJobSignal;
import com.workflowplatform.core.selfhealing.integration.statbucket.StatBucketSourcePort;
import com.workflowplatform.core.selfhealing.integration.workersession.WorkerSessionSourcePort;
import com.workflowplatform.core.selfhealing.repository.JobRecordRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

public final class SignalDetectors {
  private SignalDetectors() {}

  private static final class LoggerHolder {
    private static final org.slf4j.Logger LOG =
        org.slf4j.LoggerFactory.getLogger(IncidentDetector.class);

    private LoggerHolder() {}
  }

  @Component
  @RequiredArgsConstructor
  static class JobFailedDetector implements SignalDetector {
    private final JobLifecycleSourcePort jobs;

    @Override
    public FailureType type() {
      return FailureType.JOB_FAILED;
    }

    @Override
    public List<DetectionSignal> detect(UUID environmentId, Instant since) {
      return jobs.findFailedSince(environmentId, since).stream()
          .map(s -> toSignal(environmentId, s))
          .toList();
    }

    private DetectionSignal toSignal(UUID envId, FailedJobSignal s) {
      Map<String, Object> evidence =
          Map.of(
              "jobKey", s.zeebeJobKey() == null ? 0L : s.zeebeJobKey(),
              "retryCount", s.retryCount() == null ? 0 : s.retryCount(),
              "retryRemaining", s.retryRemaining() == null ? 0 : s.retryRemaining());
      return new DetectionSignal(
          FailureType.JOB_FAILED,
          envId,
          s.processInstanceId(),
          s.processDefinitionId(),
          s.processDefinitionVersion(),
          s.elementId(),
          s.topicName(),
          s.errorMessage(),
          s.errorClass(),
          FailureSeverity.HIGH,
          s.errorClass(),
          evidence,
          s.failedAt());
    }
  }

  @Component
  @RequiredArgsConstructor
  static class IncidentDetector implements SignalDetector {
    private static final String EVENT_TYPE = "incident.opened";
    private static final String SCHEMA_VERSION = "1.0";
    private final IncidentRepository incidents;
    private final ProcessInstanceRepository instances;
    private final OutboundWebhookPublisher outboundWebhookPublisher;

    @Override
    public FailureType type() {
      return FailureType.INCIDENT;
    }

    @Override
    public List<DetectionSignal> detect(UUID environmentId, Instant since) {
      if (environmentId == null || since == null) {
        return List.of();
      }
      Specification<IncidentEntity> specification =
          (root, query, criteriaBuilder) -> {
            Subquery<UUID> processInstanceSubquery = query.subquery(UUID.class);
            Root<ProcessInstanceEntity> processInstanceRoot =
                processInstanceSubquery.from(ProcessInstanceEntity.class);
            processInstanceSubquery
                .select(processInstanceRoot.get("id"))
                .where(
                    criteriaBuilder.equal(processInstanceRoot.get("environmentId"), environmentId));
            return criteriaBuilder.and(
                criteriaBuilder.equal(criteriaBuilder.lower(root.get("status")), "open"),
                criteriaBuilder.greaterThan(root.get("createdAt"), since),
                root.get("processInstanceId").in(processInstanceSubquery));
          };
      List<IncidentEntity> openIncidents = incidents.findAll(specification);
      if (openIncidents.isEmpty()) {
        return List.of();
      }
      Set<UUID> processInstanceIds =
          openIncidents.stream()
              .map(IncidentEntity::getProcessInstanceId)
              .filter(Objects::nonNull)
              .collect(Collectors.toSet());
      Map<UUID, ProcessInstanceEntity> processInstancesById =
          processInstanceIds.isEmpty()
              ? Map.of()
              : instances.findAllById(processInstanceIds).stream()
                  .collect(Collectors.toMap(ProcessInstanceEntity::getId, Function.identity()));
      return openIncidents.stream()
          .map(incident ->
              detectIncident(
                  environmentId,
                  incident,
                  processInstancesById.get(incident.getProcessInstanceId())))
          .toList();
    }

    private DetectionSignal detectIncident(
        UUID environmentId, IncidentEntity incident, ProcessInstanceEntity processInstance) {
      DetectionSignal signal = toSignal(environmentId, incident, processInstance);
      publishIncidentOpened(environmentId, incident, processInstance);
      return signal;
    }

    private void publishIncidentOpened(
        UUID environmentId, IncidentEntity incident, ProcessInstanceEntity processInstance) {
      Instant occurredAt =
          incident.getCreatedAt() == null ? Instant.now() : incident.getCreatedAt();
      UUID sourceEventId = createSourceEventId(environmentId, incident);
      UUID aggregateId =
          incident.getProcessInstanceId() == null
              ? incident.getId()
              : incident.getProcessInstanceId();
      UUID processDefinitionId =
          processInstance == null ? null : processInstance.getProcessDefinitionId();
      String correlationKey =
          incident.getProcessInstanceId() == null
              ? incident.getId().toString()
              : incident.getProcessInstanceId().toString();
      OutboundWebhookMessage message =
          new OutboundWebhookMessage(
              sourceEventId,
              environmentId,
              EVENT_TYPE,
              SCHEMA_VERSION,
              aggregateId,
              processDefinitionId,
              null,
              correlationKey,
              buildWebhookPayload(incident, processInstance),
              occurredAt);
      try {
        outboundWebhookPublisher.publish(message);
      } catch (RuntimeException exception) {
        LoggerHolder.LOG.warn(
            "incident_detector_webhook_publish_failed incidentId={} sourceEventId={} error={}",
            incident.getId(),
            sourceEventId,
            exception.getMessage());
      }
    }

    private UUID createSourceEventId(UUID environmentId, IncidentEntity incident) {
      String source =
          "selfhealing-incident-detector"
              + "|"
              + environmentId
              + "|"
              + incident.getId()
              + "|"
              + EVENT_TYPE;
      return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
    }

    private Map<String, Object> buildWebhookPayload(
        IncidentEntity incident, ProcessInstanceEntity processInstance) {
      Map<String, Object> payload = new LinkedHashMap<>();
      putIfNotNull(payload, "incidentId", incident.getId());
      putIfNotNull(payload, "processInstanceId", incident.getProcessInstanceId());
      putIfNotNull(
          payload,
          "processDefinitionId",
          processInstance == null ? null : processInstance.getProcessDefinitionId());
      putIfNotNull(
          payload,
          "processVersion",
          processInstance == null ? null : processInstance.getProcessVersion());
      putIfNotNull(payload, "incidentType", incident.getIncidentType());
      putIfNotBlank(payload, "incidentMessage", incident.getIncidentMessage());
      putIfNotBlank(payload, "elementId", incident.getElementId());
      putIfNotNull(payload, "status", incident.getStatus());
      putIfNotNull(payload, "retryAttempts", incident.getRetryAttempts());
      putIfNotNull(payload, "createdAt", incident.getCreatedAt());
      return Map.copyOf(payload);
    }

    private void putIfNotNull(Map<String, Object> target, String key, Object value) {
      if (value == null) {
        return;
      }
      if (value instanceof UUID uuid) {
        target.put(key, uuid.toString());
        return;
      }
      if (value instanceof Enum<?> enumValue) {
        target.put(key, enumValue.name());
        return;
      }
      target.put(key, value);
    }

    private void putIfNotBlank(Map<String, Object> target, String key, String value) {
      if (value == null || value.isBlank()) {
        return;
      }
      target.put(key, value.trim());
    }

    private DetectionSignal toSignal(
        UUID environmentId, IncidentEntity incident, ProcessInstanceEntity processInstance) {
      Map<String, Object> evidence =
          Map.of(
              "incidentId",
              incident.getId(),
              "retryAttempts",
              incident.getRetryAttempts() == null ? 0 : incident.getRetryAttempts());
      return new DetectionSignal(
          FailureType.INCIDENT,
          environmentId,
          incident.getProcessInstanceId(),
          processInstance == null ? null : processInstance.getProcessDefinitionId(),
          processInstance == null ? null : processInstance.getProcessVersion(),
          incident.getElementId(),
          null,
          incident.getIncidentMessage(),
          incident.getIncidentType(),
          FailureSeverity.HIGH,
          incident.getIncidentType(),
          evidence,
          incident.getCreatedAt());
    }
  }

  @Slf4j
  @Component
  @RequiredArgsConstructor
  static class StuckDetector implements SignalDetector {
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
        Instant reference =
            job.getActivatedAt() != null ? job.getActivatedAt() : job.getCreatedAt();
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

  @Component
  @RequiredArgsConstructor
  static class WorkerSilentDetector implements SignalDetector {
    private static final List<String> IN_FLIGHT_STATES = List.of("SENT", "RECEIVED");
    private final JobRecordRepository jobRecords;
    private final WorkerSessionSourcePort workers;
    private final ClockPort clock;

    @Value("${platform.selfhealing.silent.heartbeat-timeout-ms:120000}")
    private long heartbeatTimeoutMs;

    @Override
    public FailureType type() {
      return FailureType.WORKER_SILENT;
    }

    @Override
    public List<DetectionSignal> detect(UUID environmentId, Instant since) {
      Instant now = clock.now();
      Instant cutoff = now.minusMillis(heartbeatTimeoutMs);
      List<JobRecordEntity> stale =
          jobRecords.findStaleJobsInEnv(environmentId, IN_FLIGHT_STATES, cutoff).stream()
              .filter(j -> j.getWorkerId() != null && !j.getWorkerId().isBlank())
              .toList();
      List<DetectionSignal> signals = new ArrayList<>();
      for (JobRecordEntity job : stale) {
        var active = workers.findByWorkerId(job.getWorkerId());
        boolean silent = active.isEmpty() || active.get().lastHeartbeat().isBefore(cutoff);
        if (!silent) continue;
        if (job.getUpdatedAt().isBefore(since)) continue;
        long silentForMs = Duration.between(job.getUpdatedAt(), now).toMillis();
        signals.add(
            new DetectionSignal(
                FailureType.WORKER_SILENT,
                environmentId,
                job.getProcessInstanceId(),
                null,
                null,
                job.getElementId(),
                job.getTopicName(),
                "Worker " + job.getWorkerId() + " silent after " + silentForMs + "ms",
                "WORKER_SILENT",
                FailureSeverity.CRITICAL,
                null,
                Map.of(
                    "workerId", job.getWorkerId(),
                    "jobKey", job.getZeebeJobKey(),
                    "state", job.getState(),
                    "lastActivityAt", job.getUpdatedAt().toString(),
                    "silentForMs", silentForMs),
                job.getUpdatedAt()));
      }
      return signals;
    }
  }
}
