package com.workflowplatform.core.job.infrastructure.zeebeexport;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.job.infrastructure.persistence.entity.JobJpaEntity;
import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceJpaEntity;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JobZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG = LoggerFactory.getLogger(JobZeebeExportAdapter.class);

  private static final int INSTANCE_LOOKUP_MAX_RETRIES = 6;

  private static final long INSTANCE_LOOKUP_RETRY_DELAY_MS = 500L;

  private final JobSpringDataRepository jobs;
  private final ProcessInstanceSpringDataRepository instances;
  private final ProcessInstanceTimelineAppendPort timeline;
  private final WorkerRegistryPort workerRegistry;

  public JobZeebeExportAdapter(
      JobSpringDataRepository jobs,
      ProcessInstanceSpringDataRepository instances,
      ProcessInstanceTimelineAppendPort timeline,
      WorkerRegistryPort workerRegistry) {

    this.jobs = Objects.requireNonNull(jobs, "jobs");
    this.instances = Objects.requireNonNull(instances, "instances");
    this.timeline = Objects.requireNonNull(timeline, "timeline");
    this.workerRegistry = workerRegistry;
  }

  @Override
  public String valueType() {
    return "JOB";
  }

  @Override
  public void handle(ZeebeExportedRecord record) {
    Objects.requireNonNull(record, "record");

    long startedAtNanos = System.nanoTime();

    JsonNode value = record.value();

    if (value == null || value.isMissingNode()) {
      LOG.warn(
          "job_projection_skipped"
              + " reason=missing_value"
              + " intent={} position={} recordKey={}",
          intent(record),
          position(record),
          recordKey(record));

      return;
    }

    long jobKey = record.key() != null && record.key().value() != null ? record.key().value() : 0L;

    // Fallback: một số backend version cũ có thể đặt jobKey trong value
    if (jobKey <= 0L) {
      jobKey = value.path("jobKey").asLong();
    }

    if (jobKey <= 0L) {
      LOG.warn(
          "job_projection_skipped reason=invalid_job_key"
              + " recordKey={} valueJobKey={} intent={} position={} processInstanceKey={}",
          record.key() == null ? null : record.key().value(),
          value.path("jobKey").asLong(),
          intent(record),
          position(record),
          value.path("processInstanceKey").asLong());

      return;
    }

    String intent = intent(record);
    long position = position(record);
    long processInstanceKey = value.path("processInstanceKey").asLong();

    long elementInstanceKey = value.path("elementInstanceKey").asLong();

    String topic = value.path("type").asText(null);
    String worker = value.path("worker").asText(null);
    Long deadline = nullableLong(value.path("deadline"));

    LOG.info(
        "job_projection_started"
            + " jobKey={} intent={} position={}"
            + " recordKey={} partitionId={}"
            + " processInstanceKey={}"
            + " elementInstanceKey={} elementId={}"
            + " topic={} worker={} deadlineEpochMs={}"
            + " retries={}",
        jobKey,
        intent,
        position,
        recordKey(record),
        partitionId(record),
        processInstanceKey,
        elementInstanceKey,
        value.path("elementId").asText(null),
        topic,
        worker,
        deadline,
        value.path("retries").asInt(0));

    JobJpaEntity entity = jobs.findByZeebeJobKey(jobKey).orElseGet(JobJpaEntity::new);

    if (entity.getId() != null && entity.getPosition() >= position) {

      LOG.debug(
          "job_projection_skipped"
              + " reason=stale_record"
              + " jobKey={} intent={}"
              + " existingPosition={} incomingPosition={}"
              + " existingStatus={} processInstanceKey={}"
              + " elapsedMs={}",
          jobKey,
          intent,
          entity.getPosition(),
          position,
          entity.getStatus(),
          processInstanceKey,
          elapsedMillis(startedAtNanos));

      return;
    }

    boolean created = entity.getId() == null;
    String previousStatus = created ? null : entity.getStatus();

    if (created) {
      entity.setId(UUID.randomUUID());
    }

    entity.setZeebeJobKey(jobKey);
    entity.setPosition(position);
    entity.setTopicName(topic);
    entity.setElementId(value.path("elementId").asText(null));
    entity.setElementInstanceKey(elementInstanceKey);
    entity.setRetryCount(value.path("retries").asInt(0));
    entity.setWorkerInstanceId(worker);
    entity.setStatus(mapStatus(intent));
    entity.setErrorMessage(value.path("errorMessage").asText(null));
    entity.setCreatedAt(record.timestamp() == null ? Instant.now() : record.timestamp());

    InstanceContext instanceCtx =
        resolveInstanceContext(processInstanceKey, jobKey, intent, position);

    if (instanceCtx != null) {
      entity.setProcessInstanceId(instanceCtx.id());
    } else {
      LOG.warn(
          "job_projection_instance_unresolved"
              + " jobKey={} intent={} position={}"
              + " processInstanceKey={}",
          jobKey,
          intent,
          position,
          processInstanceKey);
    }

    JobJpaEntity saved = jobs.save(entity);
    LOG.debug("Synced JOB zeebeKey={} status={}", jobKey, entity.getStatus());

    TimelineEventType jobEvent = mapJobIntent(intent);
    if (jobEvent != null && instanceCtx != null) {

      // Enrich worker → service (best-effort, worker có thể đã rời registry).
      UUID serviceId = null;
      String serviceName = null;
      if (worker != null && workerRegistry != null) {
        try {
          var opt =
              workerRegistry.findActiveById(
                  com.workflowplatform.core.worker.domain.valueobject.WorkerId.of(worker));
          if (opt.isPresent()) {
            var w = opt.get();
            serviceId = w.serviceId().value();
            serviceName = w.serviceName() == null ? null : w.serviceName().value();
          }
        } catch (RuntimeException ignored) {
          // Worker không còn trong registry — chấp nhận null.
        }
      }

      timeline.append(
          AppendTimelineEventCommand.builder()
              .processInstanceId(instanceCtx.id())
              .environmentId(instanceCtx.environmentId())
              .occurredAt(record.timestamp() == null ? Instant.now() : record.timestamp())
              .zeebePosition(position)
              .eventType(jobEvent)
              .source(TimelineEventSource.ZEEBE_EXPORT)
              .workerInstanceId(worker)
              .workerServiceId(serviceId)
              .workerServiceName(serviceName)
              .elementId(value.path("elementId").asText(null))
              .elementInstanceKey(elementInstanceKey)
              .jobKey(jobKey)
              .topicName(topic)
              .errorMessage(value.path("errorMessage").asText(null))
              .metadata(Map.of("intent", intent))
              .build());
    }

    LOG.info(
        "job_projection_saved"
            + " jobKey={} intent={} position={}"
            + " created={} previousStatus={}"
            + " currentStatus={} processInstanceKey={}"
            + " processInstanceId={}"
            + " worker={} deadlineEpochMs={}"
            + " elapsedMs={}",
        jobKey,
        intent,
        position,
        created,
        previousStatus,
        saved.getStatus(),
        processInstanceKey,
        saved.getProcessInstanceId(),
        worker,
        deadline,
        elapsedMillis(startedAtNanos));

    if ("TIMED_OUT".equals(intent)) {
      LOG.warn(
          "job_lifecycle_timed_out"
              + " jobKey={} processInstanceKey={}"
              + " elementInstanceKey={} elementId={}"
              + " topic={} worker={}"
              + " exportedDeadlineEpochMs={}"
              + " eventTimestamp={} position={}",
          jobKey,
          processInstanceKey,
          elementInstanceKey,
          value.path("elementId").asText(null),
          topic,
          worker,
          deadline,
          record.timestamp(),
          position);
    }

    if ("COMPLETED".equals(intent)) {
      LOG.info(
          "job_lifecycle_completed"
              + " jobKey={} processInstanceKey={}"
              + " elementInstanceKey={} elementId={}"
              + " topic={} worker={}"
              + " eventTimestamp={} position={}",
          jobKey,
          processInstanceKey,
          elementInstanceKey,
          value.path("elementId").asText(null),
          topic,
          worker,
          record.timestamp(),
          position);
    }
  }

  private String mapStatus(String intent) {
    return switch (intent) {
      case "CREATED" -> "pending";
      case "ACTIVATED" -> "locked";
      case "COMPLETED" -> "completed";
      case "FAILED" -> "failed";
      case "TIMED_OUT" -> "pending";
      case "CANCELED" -> "cancelled";
      case "ERROR_THROWN" -> "incident";
      case "RETRIES_UPDATED" -> "pending";
      default -> "pending";
    };
  }

  private static TimelineEventType mapJobIntent(String intent) {
    return switch (intent) {
      case "ACTIVATED" -> TimelineEventType.JOB_ACTIVATED;
      case "COMPLETED" -> TimelineEventType.JOB_COMPLETED;
      case "FAILED" -> TimelineEventType.JOB_FAILED;
      case "CANCELED" -> TimelineEventType.JOB_CANCELED;
      default -> null;
    };
  }

  private InstanceContext resolveInstanceContext(
      long zeebeProcessInstanceKey, long jobKey, String intent, long position) {

    if (zeebeProcessInstanceKey <= 0L) {
      return null;
    }

    try {
      ProcessInstanceJpaEntity pi = resolveInstanceOrRetry(zeebeProcessInstanceKey);
      return pi == null ? null : new InstanceContext(pi.getId(), pi.getEnvironmentId());
    } catch (RuntimeException exception) {
      LOG.error(
          "job_projection_instance_lookup_failed"
              + " jobKey={} intent={} position={}"
              + " processInstanceKey={}"
              + " errorType={} errorMessage={}",
          jobKey,
          intent,
          position,
          zeebeProcessInstanceKey,
          exception.getClass().getName(),
          exception.getMessage(),
          exception);
      throw exception;
    }
  }

  private ProcessInstanceJpaEntity resolveInstanceOrRetry(long zeebeKey) {
    ProcessInstanceJpaEntity instance =
        instances.findByZeebeProcessInstanceKey(zeebeKey).orElse(null);
    if (instance != null) {
      return instance;
    }

    for (int attempt = 1; attempt <= INSTANCE_LOOKUP_MAX_RETRIES; attempt++) {
      try {
        Thread.sleep(INSTANCE_LOOKUP_RETRY_DELAY_MS);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        LOG.warn("instance_lookup_retry_interrupted zeebeKey={} attempt={}", zeebeKey, attempt);
        return null;
      }
      instance = instances.findByZeebeProcessInstanceKey(zeebeKey).orElse(null);
      if (instance != null) {
        LOG.info(
            "process_instance_lookup_recovered zeebeKey={} afterAttempts={}", zeebeKey, attempt);
        return instance;
      }
    }
    return null;
  }

  private record InstanceContext(UUID id, UUID environmentId) {}

  private static String intent(ZeebeExportedRecord record) {

    return record.intent() == null ? "" : record.intent().value();
  }

  private static long position(ZeebeExportedRecord record) {

    if (record.position() == null || record.position().value() == null) {

      return 0L;
    }

    return record.position().value();
  }

  private static Long recordKey(ZeebeExportedRecord record) {

    return record.key() == null ? null : record.key().value();
  }

  private static Integer partitionId(ZeebeExportedRecord record) {

    return record.partitionId() == null ? null : record.partitionId().value();
  }

  private static Long nullableLong(JsonNode node) {
    if (node == null || node.isMissingNode() || node.isNull()) {

      return null;
    }

    return node.asLong();
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }
}
