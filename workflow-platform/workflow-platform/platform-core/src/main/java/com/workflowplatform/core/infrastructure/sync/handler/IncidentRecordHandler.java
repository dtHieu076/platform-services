package com.workflowplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class IncidentRecordHandler implements RecordHandler {

    @PersistenceContext
    private EntityManager entityManager;

    private final ProcessInstanceLookup lookup;

    @Override
    public String getValueType() {
        return "INCIDENT";
    }

    @Override
    public void handle(JsonNode record, String intent) {
        long incidentKey = record.path("key").asLong();
        long position = record.path("position").asLong();
        long recordTimestamp = record.path("timestamp").asLong();
        JsonNode value = record.path("value");

        String status = "RESOLVED".equals(intent) ? "resolved" : "open";
        Instant resolvedAt = "RESOLVED".equals(intent)
                ? Instant.ofEpochMilli(recordTimestamp)
                : null;

        long processInstanceKey = value.path("processInstanceKey").asLong();
        UUID processInstanceId = lookup
                .findProcessInstanceIdByZeebeKey(processInstanceKey)
                .orElse(null);

        // Job info (nếu incident gắn với job)
        UUID jobId = null;
        UUID topicId = null;
        if (value.hasNonNull("jobKey") && value.path("jobKey").asLong() > 0) {
            Object[] jobInfo = lookup.findJobInfoByZeebeKey(value.path("jobKey").asLong());
            if (jobInfo != null) {
                jobId = (UUID) jobInfo[0];
                topicId = (UUID) jobInfo[1];
            }
        }

        entityManager.createNativeQuery("""
                INSERT INTO incidents (
                    id, zeebe_incident_key, process_instance_id, job_id, topic_id,
                    element_instance_key, incident_type, incident_message, status,
                    retry_attempts, created_at, updated_at, resolved_at, position
                ) VALUES (
                    gen_random_uuid(), :zeebeKey, :processInstanceId, :jobId, :topicId,
                    :elementKey, :type, :message, :status,
                    0, now(), now(), :resolvedAt, :position
                )
                ON CONFLICT (zeebe_incident_key) DO UPDATE
                SET status = EXCLUDED.status,
                    resolved_at = COALESCE(EXCLUDED.resolved_at, incidents.resolved_at),
                    updated_at = now(),
                    position = EXCLUDED.position
                WHERE incidents.position < EXCLUDED.position
                """)
                .setParameter("zeebeKey", incidentKey)
                .setParameter("processInstanceId", processInstanceId)
                .setParameter("jobId", jobId)
                .setParameter("topicId", topicId)
                .setParameter("elementKey", value.path("elementInstanceKey").asLong())
                .setParameter("type", value.path("errorType").asText("UNKNOWN"))
                .setParameter("message", value.path("errorMessage").asText(""))
                .setParameter("status", status)
                .setParameter("resolvedAt", resolvedAt)
                .setParameter("position", position)
                .executeUpdate();
    }
}
