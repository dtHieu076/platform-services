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
public class VariableRecordHandler implements RecordHandler {

    @PersistenceContext
    private EntityManager entityManager;

    private final ProcessInstanceLookup lookup;

    @Override
    public String getValueType() {
        return "VARIABLE";
    }

    @Override
    public void handle(JsonNode record, String intent) {
        if (!"CREATED".equals(intent) && !"UPDATED".equals(intent)) {
            return;
        }

        long position = record.path("position").asLong();
        long recordTimestamp = record.path("timestamp").asLong();
        JsonNode value = record.path("value");
        long processInstanceKey = value.path("processInstanceKey").asLong();
        long scopeKey = value.path("scopeKey").asLong();
        String name = value.path("name").asText();
        String val = value.path("value").asText();

        UUID processInstanceId = lookup
                .findProcessInstanceIdByZeebeKey(processInstanceKey)
                .orElse(null);

        if (processInstanceId == null) {
            log.warn("Variable '{}' đến trước ProcessInstance {} (key), skip",
                    name, processInstanceKey);
            return;
        }

        entityManager.createNativeQuery("""
                INSERT INTO process_instance_variables (
                    id, process_instance_id, variable_name, current_value,
                    scope_element_instance_key, updated_at, position
                ) VALUES (
                    gen_random_uuid(), :processInstanceId, :name, CAST(:val AS jsonb),
                    :scopeKey, :updatedAt, :position
                )
                ON CONFLICT (process_instance_id, variable_name, scope_element_instance_key)
                DO UPDATE
                SET current_value = EXCLUDED.current_value,
                    updated_at = EXCLUDED.updated_at,
                    position = EXCLUDED.position
                WHERE process_instance_variables.position < EXCLUDED.position
                """)
                .setParameter("processInstanceId", processInstanceId)
                .setParameter("name", name)
                .setParameter("val", val)
                .setParameter("scopeKey", scopeKey)
                .setParameter("updatedAt", Instant.ofEpochMilli(recordTimestamp))
                .setParameter("position", position)
                .executeUpdate();
    }
}
