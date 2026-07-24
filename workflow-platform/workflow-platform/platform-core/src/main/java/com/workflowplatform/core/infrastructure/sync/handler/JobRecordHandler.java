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
public class JobRecordHandler implements RecordHandler {

    @PersistenceContext
    private EntityManager entityManager;

    private final ProcessInstanceLookup lookup;

    @Override
    public String getValueType() {
        return "JOB";
    }

    @Override
    public void handle(JsonNode record, String intent) {
        long jobKey = record.path("key").asLong();
        long position = record.path("position").asLong();
        long recordTimestamp = record.path("timestamp").asLong();
        JsonNode value = record.path("value");

        String status = mapIntentToStatus(intent);
        Instant completedAt = isTerminalIntent(intent)
                ? Instant.ofEpochMilli(recordTimestamp)
                : null;

        int retries = value.path("retries").asInt(3);
        String errorMessage = value.hasNonNull("errorMessage")
                ? value.path("errorMessage").asText()
                : null;

        long processInstanceKey = value.path("processInstanceKey").asLong();
        UUID processInstanceId = lookup
                .findProcessInstanceIdByZeebeKey(processInstanceKey)
                .orElse(null);

        String topicName = value.path("type").asText();
        UUID topicId = lookup.findTopicIdByName(topicName).orElse(null);

        if (processInstanceId == null) {
            log.debug("Job {} arrived before process instance {}, skip",
                    jobKey, processInstanceKey);
            return;
        }

        String elementId = value.path("elementId").asText();

        entityManager.createNativeQuery("""
                INSERT INTO jobs (
                    id, zeebe_job_key, process_instance_id, element_instance_key,
                    topic_id, activity_id, activity_name, status,
                    retry_count, retry_remaining, error_message, error_details,
                    created_at, updated_at, completed_at, position
                ) VALUES (
                    gen_random_uuid(), :jobKey, :processInstanceId, :elementKey,
                    :topicId, :activityId, :activityName, :status,
                    0, :retryRemaining, :errorMsg, :errorDetails,
                    now(), now(), :completedAt, :position
                )
                ON CONFLICT (zeebe_job_key) DO UPDATE
                SET status = EXCLUDED.status,
                    retry_remaining = EXCLUDED.retry_remaining,
                    error_message = EXCLUDED.error_message,
                    completed_at = COALESCE(EXCLUDED.completed_at, jobs.completed_at),
                    updated_at = now(),
                    position = EXCLUDED.position
                WHERE jobs.position < EXCLUDED.position
                """)
                .setParameter("jobKey", jobKey)
                .setParameter("processInstanceId", processInstanceId)
                .setParameter("elementKey", value.path("elementInstanceKey").asLong())
                .setParameter("topicId", topicId)
                .setParameter("activityId", elementId)
                .setParameter("activityName", elementId)
                .setParameter("status", status)
                .setParameter("retryRemaining", retries)
                .setParameter("errorMsg", errorMessage)
                .setParameter("errorDetails",
                        value.hasNonNull("errorDetails")
                                ? value.path("errorDetails").asText()
                                : null)
                .setParameter("completedAt", completedAt)
                .setParameter("position", position)
                .executeUpdate();
    }

    private String mapIntentToStatus(String intent) {
        return switch (intent) {
            case "COMPLETED" -> "completed";
            case "FAILED", "CANCELED" -> "failed";
            case "ERROR_THROWN" -> "bpmn_error_thrown";
            default -> "pending";
        };
    }

    private boolean isTerminalIntent(String intent) {
        return "COMPLETED".equals(intent) || "ERROR_THROWN".equals(intent);
    }
}
