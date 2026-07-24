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
 * Xử lý record PROCESS_INSTANCE với bpmnElementType KHÁC PROCESS (elements
 * con).
 *
 * KHÔNG đăng ký trực tiếp làm RecordHandler.
 * Được gọi qua ProcessInstanceValueTypeDispatcher.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class ElementRecordHandler {

    @PersistenceContext
    private EntityManager entityManager;

    private final ProcessInstanceLookup lookup;

    public void handle(JsonNode record, String intent) {
        long elementInstanceKey = record.path("key").asLong();
        long position = record.path("position").asLong();
        long recordTimestamp = record.path("timestamp").asLong();
        JsonNode value = record.path("value");

        long processInstanceKey = value.path("processInstanceKey").asLong();

        String state = mapIntentToState(intent);
        Instant enteredAt = Instant.ofEpochMilli(recordTimestamp);
        Instant exitedAt = isTerminalIntent(intent) ? enteredAt : null;

        UUID processInstanceId = lookup
                .findProcessInstanceIdByZeebeKey(processInstanceKey)
                .orElse(null);

        if (processInstanceId == null) {
            log.debug("ProcessInstance chưa sync xong (key={}), skip element {}",
                    processInstanceKey, elementInstanceKey);
            return;
        }

        String elementId = value.path("elementId").asText();

        entityManager.createNativeQuery("""
                INSERT INTO process_instance_elements (
                    id, process_instance_id, element_instance_key,
                    element_id, element_name, element_type, state,
                    entered_at, exited_at, position
                ) VALUES (
                    gen_random_uuid(), :processInstanceId, :elementInstanceKey,
                    :elementId, :elementName, :elementType, :state,
                    :enteredAt, :exitedAt, :position
                )
                ON CONFLICT (element_instance_key) DO UPDATE
                SET state = EXCLUDED.state,
                    exited_at = COALESCE(EXCLUDED.exited_at, process_instance_elements.exited_at),
                    position = EXCLUDED.position
                WHERE process_instance_elements.position < EXCLUDED.position
                """)
                .setParameter("processInstanceId", processInstanceId)
                .setParameter("elementInstanceKey", elementInstanceKey)
                .setParameter("elementId", elementId)
                .setParameter("elementName", elementId) // Zeebe record không có tên riêng
                .setParameter("elementType", value.path("bpmnElementType").asText())
                .setParameter("state", state)
                .setParameter("enteredAt", enteredAt)
                .setParameter("exitedAt", exitedAt)
                .setParameter("position", position)
                .executeUpdate();
    }

    private String mapIntentToState(String intent) {
        if ("ELEMENT_COMPLETED".equals(intent))
            return "completed";
        if ("ELEMENT_TERMINATED".equals(intent))
            return "terminated";
        return "active";
    }

    private boolean isTerminalIntent(String intent) {
        return "ELEMENT_COMPLETED".equals(intent) || "ELEMENT_TERMINATED".equals(intent);
    }
}
