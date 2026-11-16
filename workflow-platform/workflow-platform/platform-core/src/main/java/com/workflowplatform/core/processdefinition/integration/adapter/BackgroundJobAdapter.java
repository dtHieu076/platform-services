package com.workflowplatform.core.processdefinition.integration.adapter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.processdefinition.integration.BackgroundJobPort;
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
 * Enqueue background job thật vào bảng {@code background_jobs}.
 *
 * <p>Dùng JdbcTemplate vì job worker (consume table này) hiện chưa có entity JPA canonical trong
 * module — insert trực tiếp với cấu trúc đã có từ migration V13 + V44 (updated_at).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BackgroundJobAdapter implements BackgroundJobPort {

  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;
  private final ClockPort clock;

  @Override
  public UUID enqueueMigration(
      UUID processDefinitionId, int targetVersion, String reason, UUID actorId) {

    UUID jobId = UUID.randomUUID();
    Instant now = clock.now();

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("processDefinitionId", processDefinitionId.toString());
    payload.put("targetVersion", targetVersion);
    payload.put("reason", reason == null ? "" : reason);
    if (actorId != null) payload.put("actorId", actorId.toString());

    String payloadJson;
    try {
      payloadJson = objectMapper.writeValueAsString(payload);
    } catch (Exception ex) {
      throw new IllegalStateException("Failed to serialize migration payload", ex);
    }

    jdbc.update(
        """
        INSERT INTO background_jobs
          (id, job_type, status, payload, created_by, created_at, updated_at)
        VALUES (?, 'MIGRATE_PROCESS_DEFINITION', 'queued', ?::jsonb, ?, ?, ?)
        """,
        jobId,
        payloadJson,
        actorId,
        Timestamp.from(now),
        Timestamp.from(now));

    log.info(
        "background_job_enqueued type=MIGRATE_PROCESS_DEFINITION jobId={} pdId={} targetVersion={}",
        jobId,
        processDefinitionId,
        targetVersion);

    return jobId;
  }
}
