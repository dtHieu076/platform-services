package com.workflowplatform.core.job.integration.zeebeexport;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.job.entity.JobEntity;
import com.workflowplatform.core.job.repository.JobRepository;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.dto.request.AppendTimelineEventRequest;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventSource;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventType;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.service.ProcessInstanceTimelineService;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JobZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG = LoggerFactory.getLogger(JobZeebeExportAdapter.class);
  private static final int INSTANCE_LOOKUP_MAX_RETRIES = 6;
  private static final long INSTANCE_LOOKUP_RETRY_DELAY_MS = 500L;

  private final JobRepository jobs;
  private final ProcessInstanceRepository instances;
  private final ProcessInstanceTimelineService timeline;
  private final WorkerRepository workerRegistry;
  private final ServiceRepository serviceRepository;
  private final UiRealtimePublisher realtime;
  private final WorkerSessionRegistry sessionRegistry;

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

    long jobKey = record.key() != null ? record.key() : 0L;

    if (jobKey <= 0L) {
      jobKey = value.path("jobKey").asLong();
    }

    if (jobKey <= 0L) {
      LOG.warn(
          "job_projection_skipped reason=invalid_job_key"
              + " recordKey={} valueJobKey={} intent={} position={} processInstanceKey={}",
          recordKey(record),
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

    JobEntity entity = jobs.findByZeebeJobKey(jobKey).orElseGet(JobEntity::new);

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

    Instant eventTimestamp = record.timestamp() == null ? Instant.now() : record.timestamp();

    if ("ACTIVATED".equals(intent)) {
      entity.setLockedAt(eventTimestamp);

      if (deadline != null && deadline > 0L) {
        entity.setLockExpiryTime(Instant.ofEpochMilli(deadline));
      }
    }

    if (created) {
      entity.setId(UUID.randomUUID());
      entity.setCreatedAt(eventTimestamp);
    }

    entity.setZeebeJobKey(jobKey);
    entity.setPosition(position);
    entity.setTopicName(topic);
    entity.setElementId(value.path("elementId").asText(null));
    entity.setElementInstanceKey(elementInstanceKey);
    entity.setRetryCount(value.path("retries").asInt(0));
    entity.setStatus(mapStatus(intent));
    entity.setErrorMessage(value.path("errorMessage").asText(null));

    InstanceContext instanceCtx =
        resolveInstanceContext(processInstanceKey, jobKey, intent, position);

    if (instanceCtx != null) {
      entity.setProcessInstanceId(instanceCtx.id());
      entity.setEnvironmentId(instanceCtx.environmentId());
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

    /*
     * Không ghi đè worker bằng null ở các event sau.
     * Record COMPLETED có thể không còn đầy đủ worker như record ACTIVATED.
     */
    if (worker != null && !worker.isBlank()) {
      entity.setWorkerInstanceId(worker);

      if (entity.getLockedByServiceId() == null) {
        try {
          // 1. Ưu tiên tra từ session registry — nguồn sự thật duy nhất biết
          //    workerId thật (Zeebe stream chỉ trả về "default").
          Optional<String> realWorkerId = sessionRegistry.findWorkerIdByJobKey(jobKey);

          // 2. Nếu có, dùng cái đó thay vì "default" từ Zeebe.
          String effectiveWorkerId = realWorkerId.orElse(worker);

          if (realWorkerId.isPresent()) {
            entity.setWorkerInstanceId(effectiveWorkerId);
          }

          // 3. Tra worker trong registry bằng effectiveWorkerId.
          workerRegistry
              .findActiveById(effectiveWorkerId)
              .ifPresentOrElse(
                  activeWorker -> {
                    entity.setLockedByServiceId(activeWorker.serviceId());
                    entity.setLockedByServiceName(activeWorker.serviceName());
                  },
                  () -> {
                    // 4. Fallback: parse serviceId từ workerId format "{serviceId}-{pod}-{nonce}"
                    UUID envId = entity.getEnvironmentId();
                    if (envId != null) {
                      extractServiceIdFromWorkerId(effectiveWorkerId, envId)
                          .ifPresent(
                              svc -> {
                                entity.setLockedByServiceId(svc.getId());
                                entity.setLockedByServiceName(svc.getName());
                              });
                    }
                  });
        } catch (RuntimeException exception) {
          LOG.warn(
              "job_projection_worker_lookup_failed"
                  + " jobKey={} worker={} intent={}"
                  + " errorType={} errorMessage={}",
              jobKey,
              worker,
              intent,
              exception.getClass().getName(),
              exception.getMessage());
        }
      }
    }

    /*
     * COMPLETED là terminal event dùng cho thống kê completed 24h.
     */
    if ("COMPLETED".equals(intent)) {
      entity.setCompletedAt(eventTimestamp);
      entity.setLockExpiryTime(null);

      if (entity.getLockedAt() != null) {
        long durationMs = Duration.between(entity.getLockedAt(), eventTimestamp).toMillis();

        entity.setProcessingDurationMs(toSafeDuration(durationMs));
      }
    }

    JobEntity saved;
    try {
      saved = jobs.save(entity);
    } catch (DataIntegrityViolationException conflict) {
      // Race: thread/partition khác đã INSERT cùng jobKey trước khi transaction này kịp commit.
      // Sau Fix A (routing theo jobKey) trường hợp này KHÔNG nên xảy ra — đây chỉ là lưới an toàn.
      saved = handleConcurrentInsertConflict(jobKey, position, entity, conflict);
    }

    LOG.debug(
        "Synced JOB zeebeKey={} status={} environmentId={}"
            + " serviceId={} completedAt={} durationMs={}",
        jobKey,
        saved.getStatus(),
        saved.getEnvironmentId(),
        saved.getLockedByServiceId(),
        saved.getCompletedAt(),
        saved.getProcessingDurationMs());

    TimelineEventType jobEvent = mapJobIntent(intent);
    if (jobEvent != null && instanceCtx != null) {
      UUID serviceId = saved.getLockedByServiceId();
      String serviceName = saved.getLockedByServiceName();
      if (worker != null && workerRegistry != null) {
        try {
          var opt = workerRegistry.findActiveById(worker);
          if (opt.isPresent()) {
            var w = opt.get();
            serviceId = w.serviceId();
            serviceName = w.serviceName();
          }
        } catch (RuntimeException ignored) {
          // Worker không còn trong registry — chấp nhận null.
        }
      }

      timeline.append(
          AppendTimelineEventRequest.builder()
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

      if ("COMPLETED".equals(intent) || "FAILED".equals(intent)) {
        boolean success = "COMPLETED".equals(intent);
        realtime.publishJobCompleted(
            instanceCtx.environmentId(),
            instanceCtx.id(),
            jobKey,
            value.path("elementId").asText(null),
            elementInstanceKey,
            topic,
            worker,
            serviceId,
            serviceName,
            success,
            value.path("errorMessage").asText(null),
            saved.getProcessingDurationMs(),
            record.timestamp() == null ? Instant.now() : record.timestamp());
      }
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

  @Override
  public void handleBatch(java.util.List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;
    // Sequential apply — giữ ordering per-instance
    for (ZeebeExportedRecord r : records) {
      handle(r);
    }
  }

  private static Integer toSafeDuration(long durationMs) {
    if (durationMs <= 0L) {
      return 0;
    }

    if (durationMs > Integer.MAX_VALUE) {
      return Integer.MAX_VALUE;
    }

    return (int) durationMs;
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
      ProcessInstanceEntity pi = resolveInstanceOrRetry(zeebeProcessInstanceKey);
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

  private ProcessInstanceEntity resolveInstanceOrRetry(long zeebeKey) {
    ProcessInstanceEntity instance = instances.findByZeebeProcessInstanceKey(zeebeKey).orElse(null);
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

  /** Fallback lookup serviceId khi worker không còn trong registry. */
  private Optional<ServiceEntity> extractServiceIdFromWorkerId(
      String workerId, UUID environmentId) {

    if (workerId == null || workerId.isBlank()) {
      return Optional.empty();
    }
    if (environmentId == null) {
      return Optional.empty();
    }

    // 1. Match nguyên workerId với service name (edge case: SDK gửi workerId = serviceId)
    Optional<ServiceEntity> direct =
        serviceRepository.findByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, workerId);
    if (direct.isPresent()) {
      return direct;
    }

    // 2. Bỏ nonce (segment cuối sau dash cuối cùng)
    int lastDash = workerId.lastIndexOf('-');
    if (lastDash <= 0) {
      // Không có dash → không thể tách theo convention
      LOG.warn(
          "worker_id_unresolvable workerId={} environmentId={} reason=no_dash_separator",
          workerId,
          environmentId);
      return Optional.empty();
    }
    String withoutNonce = workerId.substring(0, lastDash);

    Optional<ServiceEntity> withoutNonceHit =
        serviceRepository.findByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, withoutNonce);
    if (withoutNonceHit.isPresent()) {
      return withoutNonceHit;
    }

    // 3. Bỏ thêm pod (segment áp chót)
    int secondLast = withoutNonce.lastIndexOf('-');
    if (secondLast > 0) {
      Optional<ServiceEntity> withoutPodHit =
          serviceRepository.findByEnvironmentIdAndNameAndDeletedAtIsNull(
              environmentId, withoutNonce.substring(0, secondLast));
      if (withoutPodHit.isPresent()) {
        return withoutPodHit;
      }
    }

    // 4. Không resolve được — log để biết SDK đang gửi workerId sai format
    LOG.warn(
        "worker_id_unresolvable workerId={} environmentId={} "
            + "reason=no_service_match — SDK nên gửi workerId theo format "
            + "'{{serviceId}}-{{pod}}-{{nonce}}'",
        workerId,
        environmentId);
    return Optional.empty();
  }

  private record InstanceContext(UUID id, UUID environmentId) {}

  private static String intent(ZeebeExportedRecord record) {
    return record.intent() == null ? "" : record.intent();
  }

  private static long position(ZeebeExportedRecord record) {
    return record.position() == null ? 0L : record.position();
  }

  private static Long recordKey(ZeebeExportedRecord record) {
    return record.key();
  }

  private static Integer partitionId(ZeebeExportedRecord record) {
    return record.partitionId();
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

  /**
   * Khi INSERT bị conflict unique (jobKey đã tồn tại): - Nếu bản ghi hiện tại đã có position >=
   * incoming → incoming là stale, bỏ qua. - Nếu chưa → copy state từ {@code incoming} sang entity
   * đang managed rồi save lại.
   */
  private JobEntity handleConcurrentInsertConflict(
      long jobKey, long position, JobEntity incoming, DataIntegrityViolationException cause) {

    LOG.warn(
        "job_concurrent_insert_detected jobKey={} position={} error={} — reloading and re-applying",
        jobKey,
        position,
        cause.getMessage());

    JobEntity existing =
        jobs.findByZeebeJobKey(jobKey)
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "Job vanished after unique-conflict: " + jobKey, cause));

    if (existing.getPosition() >= position) {
      LOG.debug(
          "job_concurrent_insert_resolved_as_stale jobKey={} existingPos={} incomingPos={}",
          jobKey,
          existing.getPosition(),
          position);
      return existing;
    }

    copyMutableState(incoming, existing);
    return jobs.save(existing);
  }

  /** Copy mọi field mutable từ entity này sang entity kia, giữ nguyên id + createdAt của target. */
  private void copyMutableState(JobEntity from, JobEntity to) {
    to.setPosition(from.getPosition());
    to.setStatus(from.getStatus());
    to.setTopicName(from.getTopicName());
    to.setElementId(from.getElementId());
    to.setElementInstanceKey(from.getElementInstanceKey());
    to.setRetryCount(from.getRetryCount());
    to.setErrorMessage(from.getErrorMessage());
    to.setProcessInstanceId(from.getProcessInstanceId());
    to.setEnvironmentId(from.getEnvironmentId());
    to.setWorkerInstanceId(from.getWorkerInstanceId());
    to.setLockedByServiceId(from.getLockedByServiceId());
    to.setLockedByServiceName(from.getLockedByServiceName());
    to.setLockedAt(from.getLockedAt());
    to.setLockExpiryTime(from.getLockExpiryTime());
    to.setCompletedAt(from.getCompletedAt());
    to.setProcessingDurationMs(from.getProcessingDurationMs());
  }
}
