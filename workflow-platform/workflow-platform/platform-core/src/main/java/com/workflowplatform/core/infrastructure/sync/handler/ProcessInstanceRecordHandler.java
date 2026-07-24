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

/**
 * Xử lý record PROCESS_INSTANCE với bpmnElementType = PROCESS (root instance).
 *
 * KHÔNG đăng ký trực tiếp làm RecordHandler.
 * Được gọi qua ProcessInstanceValueTypeDispatcher.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class ProcessInstanceRecordHandler {

    @PersistenceContext
    private EntityManager entityManager;

    private final ProcessInstanceLookup lookup;

    public void handle(JsonNode record, String intent) {
        long zeebeKey = record.path("key").asLong();
        long position = record.path("position").asLong();
        long recordTimestamp = record.path("timestamp").asLong();
        JsonNode value = record.path("value");

        String status = mapIntentToStatus(intent);
        Instant endTime = isTerminalIntent(intent)
                ? Instant.ofEpochMilli(recordTimestamp) : null;

        String bpmnProcessId = value.path("bpmnProcessId").asText(null);
        UUID processDefinitionId = lookup.findProcessDefinitionIdByBpmnId(bpmnProcessId)
                .orElse(null);

        if (processDefinitionId == null) {
            log.warn("ProcessDefinition không tìm thấy cho bpmnProcessId={}, skip",
                    bpmnProcessId);
            return;
        }

        UUID envId = lookup.findDefaultEnvironmentId().orElse(null);
        if (envId == null) {
            log.error("Không tìm thấy environment 'default', không thể INSERT process_instances");
            return;
        }

        entityManager.createNativeQuery("""
                INSERT INTO process_instances (
                    id, environment_id, zeebe_process_instance_key,
                    process_definition_id, process_version, status,
                    started_by_type, business_key,
                    start_time, end_time, created_at, updated_at, position
                ) VALUES (
                    gen_random_uuid(), :envId, :zeebeKey,
                    :processDefinitionId, :version, :status,
                    :startedByType, :businessKey,
                    :startTime, :endTime, now(), now(), :position
                )
                ON CONFLICT (zeebe_process_instance_key) DO UPDATE
                SET status = EXCLUDED.status,
                    end_time = COALESCE(EXCLUDED.end_time, process_instances.end_time),
                    updated_at = now(),
                    position = EXCLUDED.position
                WHERE process_instances.position < EXCLUDED.position
                """)
                .setParameter("envId", envId)
                .setParameter("zeebeKey", zeebeKey)
                .setParameter("processDefinitionId", processDefinitionId)
                .setParameter("version", value.path("version").asInt(1))
                .setParameter("status", status)
                .setParameter("startedByType", "external_system")
                .setParameter("businessKey", value.path("businessKey").asText(""))
                .setParameter("startTime", Instant.ofEpochMilli(recordTimestamp))
                .setParameter("endTime", endTime)
                .setParameter("position", position)
                .executeUpdate();
    }

    private String mapIntentToStatus(String intent) {
        if ("ELEMENT_COMPLETED".equals(intent)) return "completed";
        if ("ELEMENT_TERMINATED".equals(intent)) return "terminated";
        return "running";
    }

    private boolean isTerminalIntent(String intent) {
        return "ELEMENT_COMPLETED".equals(intent) || "ELEMENT_TERMINATED".equals(intent);
    }
}
