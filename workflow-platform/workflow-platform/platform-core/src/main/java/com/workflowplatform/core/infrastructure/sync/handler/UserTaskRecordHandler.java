package com.workflowplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.infrastructure.sync.handler.ProcessInstanceLookup;
import com.workflowplatform.core.infrastructure.sync.handler.RecordHandler;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
public class UserTaskRecordHandler implements RecordHandler {

    // Process only terminal states to minimize redundant database write cycles.
    private static final Set<String> TERMINAL_INTENTS = Set.of(
        "CREATED", "ASSIGNED", "COMPLETED", "CANCELED"
    );

    @PersistenceContext
    private EntityManager entityManager;
    private final ProcessInstanceLookup lookup;

    @Override
    public String getValueType() {
        return "USER_TASK";
    }

    @Override
    public void handle(JsonNode record, String intent) {
        // Step 1: Drop transient intents to prevent database noise.
        if (!TERMINAL_INTENTS.contains(intent)) {
            return;
        }

        // Guard against corrupted Zeebe records.
        long userTaskKey = record.path("key").asLong();
        if (userTaskKey == 0) {
            log.warn("Skip user task record with invalid key: {}", record);
            return;
        }

        long position = record.path("position").asLong();
        JsonNode value = record.path("value");
        String state = mapIntentToState(intent);

        // Step 2: Ensure parent ProcessInstance exists to satisfy foreign key constraints.
        long processInstanceKey = value.path("processInstanceKey").asLong();
        UUID processInstanceId = lookup.findProcessInstanceIdByZeebeKey(processInstanceKey)
                                               .orElse(null);
        if (processInstanceId == null) {
            log.warn("ProcessInstance not synced yet for userTaskKey={}, processInstanceKey={}",
                     userTaskKey, processInstanceKey);
            return;
        }

        // Step 3: Prevent Jackson MissingNode from serializing to empty strings, which breaks jsonb casting.
        String assignee        = readNullableText(value, "assignee");
        String candidateGroups = readNullableJson(value, "candidateGroups");
        String candidateUsers  = readNullableJson(value, "candidateUsers");
        String variables       = readNullableJson(value, "variables");
        String formKey         = readNullableText(value, "formKey");
        String bpmnProcessId   = readNullableText(value, "bpmnProcessId");

        Integer priority  = value.hasNonNull("priority") ? value.get("priority").asInt() : null;
        Long dueDate      = value.hasNonNull("dueDate") ? value.get("dueDate").asLong() : null;
        Long followUpDate = value.hasNonNull("followUpDate") ? value.get("followUpDate").asLong() : null;

        // Step 4: Idempotent UPSERT: Reject out-of-order Zeebe records using event position check.
        entityManager.createNativeQuery("""
            INSERT INTO user_tasks (
                id, environment_id, zeebe_user_task_key, process_instance_id,
                element_instance_key, bpmn_element_id, bpmn_process_id,
                state, assignee, candidate_groups, candidate_users,
                variables, form_key, priority, due_date, follow_up_date,
                created_at, updated_at, claimed_at, completed_at, position
            ) VALUES (
                gen_random_uuid(), :envId, :userTaskKey, :processInstanceId,
                :elementInstanceKey, :bpmnElementId, :bpmnProcessId,
                :state, :assignee,
                CAST(:candidateGroups AS jsonb), CAST(:candidateUsers AS jsonb),
                CAST(:variables AS jsonb), :formKey, :priority,
                to_timestamp(:dueDate / 1000.0), to_timestamp(:followUpDate / 1000.0),
                now(), now(),
                CASE WHEN :state = 'claimed'   THEN now() ELSE NULL END,
                CASE WHEN :state = 'completed' THEN now() ELSE NULL END,
                :position
            )
            ON CONFLICT (zeebe_user_task_key) DO UPDATE SET
                state            = EXCLUDED.state,
                assignee         = EXCLUDED.assignee,
                candidate_groups = EXCLUDED.candidate_groups,
                candidate_users  = EXCLUDED.candidate_users,
                variables        = COALESCE(EXCLUDED.variables, user_tasks.variables),
                priority         = COALESCE(EXCLUDED.priority, user_tasks.priority),
                updated_at       = now(),
                claimed_at       = CASE WHEN EXCLUDED.state = 'claimed'   AND user_tasks.claimed_at   IS NULL THEN now() ELSE user_tasks.claimed_at   END,
                completed_at     = CASE WHEN EXCLUDED.state = 'completed' AND user_tasks.completed_at IS NULL THEN now() ELSE user_tasks.completed_at END,
                position         = EXCLUDED.position
            WHERE user_tasks.position < EXCLUDED.position
            """)
            .setParameter("envId", lookup.findDefaultEnvironmentId().orElse(null))
            .setParameter("userTaskKey", userTaskKey)
            .setParameter("processInstanceId", processInstanceId)
            .setParameter("elementInstanceKey", value.path("elementInstanceKey").asLong())
            .setParameter("bpmnElementId", value.path("elementId").asText())
            .setParameter("bpmnProcessId", bpmnProcessId)
            .setParameter("state", state)
            .setParameter("assignee", assignee)
            .setParameter("candidateGroups", candidateGroups)
            .setParameter("candidateUsers", candidateUsers)
            .setParameter("variables", variables)
            .setParameter("formKey", formKey)
            .setParameter("priority", priority)
            .setParameter("dueDate", dueDate != null ? dueDate : 0L)
            .setParameter("followUpDate", followUpDate != null ? followUpDate : 0L)
            .setParameter("position", position)
            .executeUpdate();
    }

    private String mapIntentToState(String intent) {
        return switch (intent) {
            case "COMPLETED" -> "completed";
            case "ASSIGNED"  -> "claimed";
            case "CANCELED"  -> "canceled";
            case "CREATED"   -> "created";
            default -> throw new IllegalStateException("Unhandled intent: " + intent);
        };
    }

    private String readNullableText(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.get(field).asText() : null;
    }

    private String readNullableJson(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child == null || child.isNull() || child.isMissingNode()) 
               ? null : child.toString();
    }
}