package com.workflowplatform.core.processdefinition.integration.adapter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.processdefinition.integration.ProcessInstanceBulkActionPort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Enqueue background job cho bulk action trên process instances. Consumer (job worker) đọc từ bảng
 * {@code background_jobs} để terminate/suspend instance theo processDefinitionId.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessInstanceBulkActionAdapter implements ProcessInstanceBulkActionPort {

  private static final String JOB_TERMINATE = "TERMINATE_INSTANCES_FOR_ARCHIVE";
  private static final String JOB_SUSPEND = "SUSPEND_INSTANCES_FOR_PROCESS";

  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;
  private final ClockPort clock;

  @Override
  public UUID requestArchiveTermination(UUID processDefinitionId, String reason, UUID actorId) {
    return enqueue(JOB_TERMINATE, processDefinitionId, reason, actorId);
  }

  @Override
  public UUID requestSuspendRunningInstances(
      UUID processDefinitionId, String reason, UUID actorId) {
    return enqueue(JOB_SUSPEND, processDefinitionId, reason, actorId);
  }

  private UUID enqueue(String jobType, UUID pdId, String reason, UUID actorId) {
    UUID jobId = UUID.randomUUID();
    Instant now = clock.now();

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("processDefinitionId", pdId.toString());
    payload.put("reason", reason == null ? "" : reason);
    if (actorId != null) payload.put("actorId", actorId.toString());

    String payloadJson;
    try {
      payloadJson = objectMapper.writeValueAsString(payload);
    } catch (Exception ex) {
      throw new IllegalStateException("Failed to serialize bulk-action payload", ex);
    }

    jdbc.update(
        """
        INSERT INTO background_jobs
          (id, job_type, status, payload, created_by, created_at, updated_at)
        VALUES (?, ?, 'queued', ?::jsonb, ?, ?, ?)
        """,
        jobId,
        jobType,
        payloadJson,
        actorId,
        Timestamp.from(now),
        Timestamp.from(now));

    log.info("background_job_enqueued type={} jobId={} pdId={}", jobType, jobId, pdId);
    return jobId;
  }
}
