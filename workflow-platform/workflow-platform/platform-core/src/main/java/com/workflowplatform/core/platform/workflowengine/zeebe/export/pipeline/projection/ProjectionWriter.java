package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.incident.pipeline.IncidentState;
import com.workflowplatform.core.job.pipeline.JobState;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.processinstance.pipeline.ElementInstanceState;
import com.workflowplatform.core.processinstance.pipeline.ProcessInstanceState;
import com.workflowplatform.core.usertask.pipeline.UserTaskState;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProjectionWriter {

    private static final Logger LOG = LoggerFactory.getLogger(ProjectionWriter.class);
    private static final int VARIABLE_COLUMNS = 7;
    private final PShardStateStoreRegistry stateStores;
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public void writeBatch(int pShardId, List<ProjectionPendingEntry> entries) {
        if (entries == null || entries.isEmpty())
            return;
        PShardStateStore store = stateStores.get(pShardId);

        // Group theo valueType
        Map<String, List<ProjectionPendingEntry>> byType = new LinkedHashMap<>();
        for (ProjectionPendingEntry e : entries) {
            String vt = e.valueType().trim().toUpperCase();
            byType.computeIfAbsent(vt, k -> new ArrayList<>()).add(e);
        }

        // Xử lý theo thứ tự ưu tiên: PI trước element, v.v. (giữ FK)
        for (String vt : List.of(
                "PROCESS_INSTANCE", "ELEMENT_INSTANCE", "JOB", "INCIDENT", "USER_TASK", "VARIABLE")) {
            List<ProjectionPendingEntry> group = byType.remove(vt);
            if (group == null || group.isEmpty())
                continue;
            try {
                switch (vt) {
                    case "PROCESS_INSTANCE" -> projectProcessInstances(store, group);
                    case "ELEMENT_INSTANCE" -> projectElements(store, group);
                    case "JOB" -> projectJobs(store, group);
                    case "INCIDENT" -> projectIncidents(store, group);
                    case "USER_TASK" -> projectUserTasks(store, group);
                    case "VARIABLE" -> projectVariables(store, group);
                }
            } catch (RuntimeException ex) {
                LOG.error(
                        "projection_type_failed pShard={} type={} count={} error={}",
                        pShardId,
                        vt,
                        group.size(),
                        ex.getMessage(),
                        ex);
                throw ex;
            }
        }

        // Các type không nhận ra — log và bỏ
        for (String vt : byType.keySet()) {
            LOG.debug("projection_skip valueType={} count={}", vt, byType.get(vt).size());
        }
    }

    private void projectProcessInstances(
            PShardStateStore store, List<ProjectionPendingEntry> entries) {
        Map<Long, ProcessInstanceState> byKey = new LinkedHashMap<>(entries.size());
        for (ProjectionPendingEntry e : entries) {
            ProcessInstanceState s = store
                    .get(KeySpace.PROCESS_INSTANCE, e.entityKey(), ProcessInstanceState.class)
                    .orElse(null);
            if (s == null)
                continue;
            byKey.put(s.zeebeProcessInstanceKey(), s);
        }
        if (byKey.isEmpty())
            return;
        List<ProcessInstanceState> states = new ArrayList<>(byKey.values());

        for (List<ProcessInstanceState> chunk : ProjectionUpsertBuilder.chunk(states, 12)) {
            String sql = ProjectionUpsertBuilder.build(
                    "process_instance_projection",
                    List.of(
                            "id",
                            "zeebe_process_instance_key",
                            "environment_id",
                            "process_definition_id",
                            "process_version",
                            "process_key",
                            "business_key",
                            "status",
                            "started_by_type",
                            "start_time",
                            "end_time",
                            "projected_at"),
                    chunk.size(),
                    "(zeebe_process_instance_key)",
                    List.of("status", "end_time", "projected_at"));

            List<Object> params = new ArrayList<>(chunk.size() * 12);
            Instant now = Instant.now();
            for (ProcessInstanceState s : chunk) {
                params.add(s.id());
                params.add(s.zeebeProcessInstanceKey());
                params.add(s.environmentId());
                params.add(s.processDefinitionId());
                params.add(s.processVersion());
                params.add(s.processKey());
                params.add(s.businessKey());
                params.add(s.status());
                params.add("system");
                params.add(ts(s.startTime()));
                params.add(ts(s.endTime()));
                params.add(Timestamp.from(now));
            }
            jdbc.update(sql, params.toArray());
        }
    }

    private void projectElements(PShardStateStore store, List<ProjectionPendingEntry> entries) {
        Map<Long, ElementInstanceState> byKey = new LinkedHashMap<>(entries.size());
        for (ProjectionPendingEntry e : entries) {
            ElementInstanceState s = store
                    .get(KeySpace.ELEMENT_INSTANCE, e.entityKey(), ElementInstanceState.class)
                    .orElse(null);
            if (s == null)
                continue;
            byKey.put(s.elementInstanceKey(), s);
        }
        if (byKey.isEmpty())
            return;
        List<ElementInstanceState> states = new ArrayList<>(byKey.values());

        for (List<ElementInstanceState> chunk : ProjectionUpsertBuilder.chunk(states, 11)) {
            String sql = ProjectionUpsertBuilder.build(
                    "element_instance_projection",
                    List.of(
                            "id",
                            "process_instance_id",
                            "element_instance_key",
                            "element_id",
                            "element_name",
                            "element_type",
                            "state",
                            "position",
                            "activated_at",
                            "completed_at",
                            "projected_at"),
                    chunk.size(),
                    "(element_instance_key)",
                    List.of(
                            "state",
                            "element_name",
                            "element_type",
                            "position",
                            "completed_at",
                            "projected_at"));

            List<Object> params = new ArrayList<>(chunk.size() * 11);
            Instant now = Instant.now();
            for (ElementInstanceState s : chunk) {
                params.add(UUID.randomUUID());
                params.add(s.processInstanceId());
                params.add(s.elementInstanceKey());
                params.add(s.elementId());
                params.add(s.elementName());
                params.add(s.elementType());
                params.add(s.status());
                params.add(s.lastPosition());
                params.add(ts(s.startedAt()));
                params.add(ts(s.endedAt()));
                params.add(Timestamp.from(now));
            }
            jdbc.update(sql, params.toArray());
        }
    }

    private void projectJobs(PShardStateStore store, List<ProjectionPendingEntry> entries) {
        Map<Long, JobState> byKey = new LinkedHashMap<>(entries.size());
        for (ProjectionPendingEntry e : entries) {
            JobState s = store.get(KeySpace.JOB, e.entityKey(), JobState.class).orElse(null);
            if (s == null)
                continue;
            byKey.put(s.zeebeKey(), s);
        }
        if (byKey.isEmpty())
            return;
        List<JobState> states = new ArrayList<>(byKey.values());

        for (List<JobState> chunk : ProjectionUpsertBuilder.chunk(states, 32)) {
            String sql = ProjectionUpsertBuilder.build(
                    "job_projection",
                    List.of(
                            "zeebe_key",
                            "intent",
                            "status",
                            "worker",
                            "worker_instance_id",
                            "locked_by_service_id",
                            "locked_by_service_name",
                            "lock_expiry_time",
                            "retries",
                            "retry_count",
                            "retry_remaining",
                            "error_code",
                            "error_message",
                            "process_instance_key",
                            "process_instance_id",
                            "process_key",
                            "business_key",
                            "process_definition_id",
                            "element_instance_key",
                            "element_id",
                            "element_name",
                            "topic_id",
                            "topic_name",
                            "bpmn_process_id",
                            "created_at",
                            "activated_at",
                            "completed_at",
                            "failed_at",
                            "canceled_at",
                            "processing_duration_ms",
                            "environment_id",
                            "projected_at"),
                    chunk.size(),
                    "(zeebe_key)",
                    List.of(
                            "intent",
                            "status",
                            "worker",
                            "worker_instance_id",
                            "locked_by_service_id",
                            "locked_by_service_name",
                            "lock_expiry_time",
                            "retries",
                            "retry_count",
                            "retry_remaining",
                            "error_code",
                            "error_message",
                            "process_instance_key",
                            "process_instance_id",
                            "process_key",
                            "business_key",
                            "process_definition_id",
                            "element_instance_key",
                            "element_id",
                            "element_name",
                            "topic_id",
                            "topic_name",
                            "bpmn_process_id",
                            "activated_at",
                            "completed_at",
                            "failed_at",
                            "canceled_at",
                            "processing_duration_ms",
                            "environment_id",
                            "projected_at"));

            List<Object> params = new ArrayList<>(chunk.size() * 32);
            Instant now = Instant.now();
            for (JobState s : chunk) {
                params.add(s.zeebeKey());
                params.add(s.intent());
                params.add(s.status());
                params.add(s.worker());
                params.add(s.workerInstanceId());
                params.add(s.lockedByServiceId());
                params.add(s.lockedByServiceName());
                params.add(ts(s.lockExpiryTime()));
                params.add(s.retries());
                params.add(s.retryCount());
                params.add(s.retryRemaining());
                params.add(s.errorCode());
                params.add(s.errorMessage());
                params.add(s.processInstanceKey());
                params.add(s.processInstanceId());
                params.add(s.processKey());
                params.add(s.businessKey());
                params.add(s.processDefinitionId());
                params.add(s.elementInstanceKey());
                params.add(s.elementId());
                params.add(s.elementName());
                params.add(s.topicId());
                params.add(s.topicName());
                params.add(s.bpmnProcessId());
                params.add(ts(s.createdAt()));
                params.add(ts(s.activatedAt()));
                params.add(ts(s.completedAt()));
                params.add(ts(s.failedAt()));
                params.add(ts(s.canceledAt()));
                params.add(s.processingDurationMs());
                params.add(s.environmentId());
                params.add(Timestamp.from(now));
            }
            jdbc.update(sql, params.toArray());
        }
    }

    private void projectIncidents(PShardStateStore store, List<ProjectionPendingEntry> entries) {
        Map<Long, IncidentState> byKey = new LinkedHashMap<>(entries.size());
        for (ProjectionPendingEntry e : entries) {
            IncidentState s = store.get(KeySpace.INCIDENT, e.entityKey(), IncidentState.class).orElse(null);
            if (s == null)
                continue;
            byKey.put(s.zeebeIncidentKey(), s);
        }
        if (byKey.isEmpty())
            return;
        List<IncidentState> states = new ArrayList<>(byKey.values());

        for (List<IncidentState> chunk : ProjectionUpsertBuilder.chunk(states, 15)) {
            String sql = ProjectionUpsertBuilder.build(
                    "incident_projection",
                    List.of(
                            "id",
                            "zeebe_incident_key",
                            "process_instance_id",
                            "process_definition_id",
                            "zeebe_job_key",
                            "element_instance_key",
                            "element_id",
                            "incident_type",
                            "incident_message",
                            "status",
                            "topic_id",
                            "environment_id",
                            "created_at",
                            "resolved_at",
                            "projected_at"),
                    chunk.size(),
                    "(zeebe_incident_key)",
                    List.of("status", "resolved_at", "incident_message", "projected_at"));

            List<Object> params = new ArrayList<>(chunk.size() * 15);
            Instant now = Instant.now();
            for (IncidentState s : chunk) {
                params.add(UUID.randomUUID());
                params.add(s.zeebeIncidentKey());
                params.add(s.processInstanceId());
                params.add(s.processDefinitionId());
                params.add(s.zeebeJobKey());
                params.add(s.elementInstanceKey());
                params.add(s.elementId());
                params.add(s.incidentType());
                params.add(s.incidentMessage());
                params.add(s.status());
                params.add(s.topicId());
                params.add(s.environmentId());
                params.add(ts(s.createdAt()));
                params.add(ts(s.resolvedAt()));
                params.add(Timestamp.from(now));
            }
            jdbc.update(sql, params.toArray());
        }
    }

    private void projectUserTasks(PShardStateStore store, List<ProjectionPendingEntry> entries) {
        Map<Long, UserTaskState> byKey = new LinkedHashMap<>(entries.size());
        for (ProjectionPendingEntry e : entries) {
            UserTaskState s = store.get(KeySpace.USER_TASK, e.entityKey(), UserTaskState.class).orElse(null);
            if (s == null)
                continue;
            byKey.put(s.zeebeUserTaskKey(), s);
        }
        if (byKey.isEmpty())
            return;
        List<UserTaskState> states = new ArrayList<>(byKey.values());

        for (List<UserTaskState> chunk : ProjectionUpsertBuilder.chunk(states, 15)) {
            String sql = ProjectionUpsertBuilder.build(
                    "user_task_projection",
                    List.of(
                            "id",
                            "zeebe_user_task_key",
                            "environment_id",
                            "process_instance_id",
                            "element_instance_key",
                            "bpmn_element_id",
                            "bpmn_process_id",
                            "state",
                            "assignee",
                            "form_key",
                            "priority",
                            "created_at",
                            "claimed_at",
                            "completed_at",
                            "projected_at"),
                    chunk.size(),
                    "(zeebe_user_task_key)",
                    List.of("state", "assignee", "claimed_at", "completed_at", "projected_at"));

            List<Object> params = new ArrayList<>(chunk.size() * 15);
            Instant now = Instant.now();
            for (UserTaskState s : chunk) {
                params.add(s.id());
                params.add(s.zeebeUserTaskKey());
                params.add(s.environmentId());
                params.add(s.processInstanceId());
                params.add(s.elementInstanceKey());
                params.add(s.elementId());
                params.add(s.bpmnProcessId());
                params.add(s.state());
                params.add(s.assignee());
                params.add(s.formKey());
                params.add(s.priority());
                params.add(ts(s.createdAt()));
                params.add(ts(s.claimedAt()));
                params.add(ts(s.completedAt()));
                params.add(Timestamp.from(now));
            }
            jdbc.update(sql, params.toArray());
        }
    }

    private void projectVariables(PShardStateStore store, List<ProjectionPendingEntry> entries) {
        Map<Long, List<ProjectionPendingEntry>> byPi = new LinkedHashMap<>();
        for (ProjectionPendingEntry e : entries) {
            byPi.computeIfAbsent(e.entityKey(), k -> new ArrayList<>()).add(e);
        }

        for (Map.Entry<Long, List<ProjectionPendingEntry>> group : byPi.entrySet()) {
            long piKey = group.getKey();
            ProcessInstanceState pi = store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class)
                    .orElse(null);
            if (pi == null) {
                LOG.warn(
                        "variable_projection_pi_missing piKey={} — will retry (transient)", piKey);
                continue;
            }

            List<VarRow> rows = new ArrayList<>();
            store.scanVariablesForInstance(
                    piKey, varState -> rows.add(VarRow.from(varState, objectMapper)));
            if (rows.isEmpty())
                continue;

            for (List<VarRow> chunk : ProjectionUpsertBuilder.chunk(rows, VARIABLE_COLUMNS)) {
                String sql = buildVariableUpsertSql(chunk.size());
                List<Object> params = new ArrayList<>(chunk.size() * VARIABLE_COLUMNS);
                Instant now = Instant.now();
                for (VarRow r : chunk) {
                    params.add(UUID.randomUUID());
                    params.add(r.processInstanceId);
                    params.add(r.name);
                    params.add(r.scopeKey);
                    params.add(r.valueJson);
                    params.add(ts(r.updatedAt));
                    params.add(Timestamp.from(now));
                }
                jdbc.update(sql, params.toArray());
            }
        }
    }

    private String buildVariableUpsertSql(int rowCount) {
        StringBuilder sql = new StringBuilder();
        sql.append(
                "INSERT INTO variable_projection ("
                        + "id, process_instance_id, variable_name, scope_element_instance_key, "
                        + "variable_value, updated_at, projected_at) VALUES ");
        for (int i = 0; i < rowCount; i++) {
            if (i > 0)
                sql.append(", ");
            sql.append("(?, ?, ?, ?, CAST(? AS jsonb), ?, ?)");
        }
        sql.append(
                " ON CONFLICT (process_instance_id, variable_name, scope_element_instance_key)"
                        + " DO UPDATE SET variable_value = EXCLUDED.variable_value,"
                        + " updated_at = EXCLUDED.updated_at, projected_at = EXCLUDED.projected_at");
        return sql.toString();
    }

    private record VarRow(
            UUID processInstanceId, String name, Long scopeKey, String valueJson, Instant updatedAt) {

        /** FIX P0 #1: nhận objectMapper từ caller thay vì tự tạo mới. */
        static VarRow from(
                com.workflowplatform.core.processinstance.pipeline.VariableState s,
                ObjectMapper objectMapper) {
            return new VarRow(
                    s.processInstanceId(), s.name(), s.scopeKey(), toJsonSafe(s.value(), objectMapper),
                    s.updatedAt());
        }

        private static String toJsonSafe(Object v, ObjectMapper objectMapper) {
            try {
                return objectMapper.writeValueAsString(v == null ? Map.of() : v);
            } catch (JsonProcessingException e) {
                return "{}";
            }
        }
    }

    private static Timestamp ts(Instant i) {
        return i == null ? null : Timestamp.from(i);
    }
}