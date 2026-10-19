package com.workflowplatform.core.job.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.Reducer;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnElementNameResolver;
import com.workflowplatform.core.processinstance.pipeline.ProcessInstanceState;
import com.workflowplatform.core.shared.port.CachePort;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.rocksdb.WriteBatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Reducer cho JOB — chuyển chuỗi sự kiện Zeebe thành state duy nhất cho job key.
 *
 * <p>Idempotent: nếu record có position ≤ state.lastPosition thì bỏ qua.
 */
@Component
@RequiredArgsConstructor
public class JobReducer implements Reducer {

  private static final Logger LOG = LoggerFactory.getLogger(JobReducer.class);

  private static final String WORKER_CACHE_PREFIX = "zeebe:jobw:";
  private static final String ENV_CACHE_PREFIX = "zeebe:env:";

  private final CachePort cache;
  private final BpmnElementNameResolver names;

  @Override
  public String valueType() {
    return "JOB";
  }

  @Override
  public void reduce(ZeebeExportedRecord record, PShardStateStore store, WriteBatch batch) {
    JsonNode v = record.value();
    if (v == null || v.isMissingNode()) return;

    // ---- 1. Job key ----
    Long jobKeyBoxed = record.jobKey();
    if (jobKeyBoxed == null || jobKeyBoxed <= 0L) {
      jobKeyBoxed = v.path("jobKey").asLong();
    }
    if (jobKeyBoxed == null || jobKeyBoxed <= 0L) return;
    final long jobKey = jobKeyBoxed;

    String intent = record.intent() == null ? "" : record.intent();
    long pos = record.position() == null ? 0L : record.position();
    Instant at = record.timestamp() == null ? Instant.now() : record.timestamp();

    // ---- 2. Idempotency check ----
    JobState current = store.get(KeySpace.JOB, jobKey, JobState.class).orElse(null);
    if (current != null && current.lastPosition() >= pos) {
      LOG.trace(
          "job_reducer_skip_stale key={} statePos={} incomingPos={}",
          jobKey,
          current.lastPosition(),
          pos);
      return;
    }

    // ---- 3. Process instance lookup ----
    long piKey = v.path("processInstanceKey").asLong();
    ProcessInstanceState pi =
        piKey > 0L
            ? store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class).orElse(null)
            : null;

    // ---- 4. Environment: từ current, từ pi, hoặc fallback cache "zeebe:env:" ----
    UUID envId = current != null ? current.environmentId() : resolveEnv(pi, piKey);
    if (envId == null) {
      LOG.debug("job_reducer_env_missing key={} piKey={}", jobKey, piKey);
      return;
    }

    // ---- 5. Base state ----
    JobState base = current != null ? current : JobState.initial(jobKey, envId, at, pos);

    // ---- 6. Worker cache — Core ghi lúc dispatch:
    //         "workerInstanceId\u001FserviceId\u001FserviceName" ----
    String[] w =
        cache
            .get(WORKER_CACHE_PREFIX + jobKey, String.class)
            .map(s -> s.split("\u001F", -1))
            .orElse(null);

    // ---- 7. Resolved values ----
    UUID resolvedProcessInstanceId =
        pi != null
            ? pi.id()
            : (piKey > 0L
                ? ProcessInstanceEntity.deterministicId(piKey)
                : base.processInstanceId());

    String resolvedElementId = v.path("elementId").asText(base.elementId());

    String resolvedElementName =
        pi != null
            ? names.nameOf(pi.processDefinitionId(), pi.processVersion(), resolvedElementId)
            : base.elementName();

    Integer resolvedDurationMs;
    if ("COMPLETED".equals(intent) || "FAILED".equals(intent)) {
      Instant startRef = base.activatedAt() != null ? base.activatedAt() : base.createdAt();
      resolvedDurationMs = (int) Duration.between(startRef, at).toMillis();
    } else {
      resolvedDurationMs = base.processingDurationMs();
    }

    // ---- 8. Build next state ----
    String status = statusFor(intent);

    JobState next =
        new JobState(
            base.zeebeKey(),
            status == null ? base.status() : status,
            intent,
            v.path("worker").asText(base.worker()),
            (w != null && w.length > 0 && !w[0].isBlank())
                ? w[0]
                : v.path("workerInstanceId").asText(base.workerInstanceId()),
            (w != null && w.length > 1 && !w[1].isBlank())
                ? UUID.fromString(w[1])
                : base.lockedByServiceId(),
            (w != null && w.length > 2 && !w[2].isBlank()) ? w[2] : base.lockedByServiceName(),
            base.lockExpiryTime(),
            v.path("retries").isMissingNode()
                ? base.retries()
                : v.path("retries").asInt(base.retries()),
            base.retryCount(),
            v.path("retries").isMissingNode() ? base.retryRemaining() : v.path("retries").asInt(),
            v.path("errorCode").asText(base.errorCode()),
            v.path("errorMessage").asText(base.errorMessage()),
            piKey > 0L ? piKey : base.processInstanceKey(),
            resolvedProcessInstanceId,
            v.path("bpmnProcessId").asText(base.processKey()),
            pi != null && pi.businessKey() != null ? pi.businessKey() : base.businessKey(),
            pi != null ? pi.processDefinitionId() : base.processDefinitionId(),
            v.path("elementInstanceKey").isMissingNode()
                ? base.elementInstanceKey()
                : v.path("elementInstanceKey").asLong(),
            resolvedElementId,
            resolvedElementName,
            base.topicId(),
            v.path("type").asText(base.topicName()),
            v.path("bpmnProcessId").asText(base.bpmnProcessId()),
            base.createdAt(),
            "ACTIVATED".equals(intent) ? at : base.activatedAt(),
            "COMPLETED".equals(intent) ? at : base.completedAt(),
            "FAILED".equals(intent) ? at : base.failedAt(),
            "CANCELED".equals(intent) ? at : base.canceledAt(),
            resolvedDurationMs,
            base.environmentId(),
            pos);

    store.put(KeySpace.JOB, jobKey, next, batch);
  }

  // ============================================================
  // HELPERS
  // ============================================================

  private static String statusFor(String intent) {
    return switch (intent) {
      case "CREATED", "RETRIES_UPDATED" -> "pending";
      case "ACTIVATED" -> "locked";
      case "COMPLETED" -> "completed";
      case "FAILED" -> "failed";
      case "CANCELED" -> "cancelled";
      case "ERROR_THROWN" -> "incident";
      default -> null;
    };
  }

  /**
   * Resolve environmentId. Ưu tiên từ ProcessInstanceState (đã reduce), fallback về cache {@code
   * zeebe:env:<piKey>} do {@code ProcessInstanceCommandServiceImpl.start()} ghi.
   */
  private UUID resolveEnv(ProcessInstanceState pi, long piKey) {
    if (pi != null) return pi.environmentId();
    if (piKey <= 0L) return null;
    return cache
        .get(ENV_CACHE_PREFIX + piKey, String.class)
        .map(
            s -> {
              try {
                return UUID.fromString(s);
              } catch (IllegalArgumentException e) {
                return null;
              }
            })
        .orElse(null);
  }
}
