package com.workflowplatform.core.selfhealing.tool;

import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FailureReadToolsTest extends ToolTestBase {

    // ── get_failure_overview ─────────────────────────────────

    @Test
    @DisplayName("get_failure_overview trả tất cả field cần thiết")
    void getFailureOverview_returnsAllFields() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("get_failure_overview", f, Map.of());

        assertThat(r.isOk()).isTrue();
        assertThat(r.data())
                .containsEntry("id", f.getId().toString())
                .containsEntry("type", "JOB_FAILED")
                .containsEntry("severity", "HIGH")
                .containsEntry("elementId", "task-A")
                .containsEntry("jobType", "payment-topic")
                .containsEntry("errorCode", "JOB_NO_RETRIES")
                .containsEntry("affectedCount", 0);
    }

    // ── list_affected_instances ──────────────────────────────

    @Test
    @DisplayName("list_affected_instances phân trang đúng")
    void listAffectedInstances_paginates() {
        UUID pi1 = UUID.randomUUID();
        UUID pi2 = UUID.randomUUID();
        UUID pi3 = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(pi1, pi2, pi3);

        var r = invoke("list_affected_instances", f,
                Map.of("limit", 2, "cursor", 0));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("total", 3).containsEntry("hasMore", true);
        assertThat((List<?>) r.data().get("instances")).hasSize(2);
    }

    @Test
    @DisplayName("list_affected_instances failure không có instance → total 0")
    void listAffectedInstances_empty() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("list_affected_instances", f, Map.of());

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("total", 0).containsEntry("hasMore", false);
    }

    // ── check_success_criteria ───────────────────────────────

    @Test
    @DisplayName("check_success_criteria NO_RECURRENCE pass khi fingerprint không có trong DB")
    void checkSuccessCriteria_noRecurrencePasses() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("check_success_criteria", f, Map.of(
                "criteria", List.of(Map.of(
                        "type", "NO_RECURRENCE",
                        "args", Map.of("fingerprint", "fp-không-tồn-tại-12345",
                                "windowMinutes", 30)))));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("allPass", true);
    }

    @Test
    @DisplayName("check_success_criteria NO_RECURRENCE fail khi có failure gần đây")
    void checkSuccessCriteria_noRecurrenceFailsWhenRecent() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("check_success_criteria", f, Map.of(
                "criteria", List.of(Map.of(
                        "type", "NO_RECURRENCE",
                        "args", Map.of("fingerprint", f.getFingerprint(),
                                "windowMinutes", 30)))));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("allPass", false);
    }

    @Test
    @DisplayName("check_success_criteria UNKNOWN không được coi là PASS")
    void checkSuccessCriteria_unknownIsNotPass() {
        FailureEntity f = createMinimalFailure();

        // Thiếu instanceId → UNKNOWN
        var r = invoke("check_success_criteria", f, Map.of(
                "criteria", List.of(Map.of(
                        "type", "INCIDENT_CLOSED",
                        "args", Map.of()))));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("allPass", false);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> results = (List<Map<String, Object>>) r.data().get("results");
        assertThat(results.get(0)).containsEntry("outcome", "UNKNOWN");
    }

    @Test
    @DisplayName("check_success_criteria rỗng → error")
    void checkSuccessCriteria_emptyCriteria() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("check_success_criteria", f, Map.of("criteria", List.of()));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("CRITERIA_REQUIRED");
    }

    // ── run_analyzer ─────────────────────────────────────────

    @Test
    @DisplayName("run_analyzer RETRY_PATTERN không có data → 0 finding")
    void runAnalyzer_emptyData() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("run_analyzer", f, Map.of("analyzer", "RETRY_PATTERN"));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("count", 0);
    }

    @Test
    @DisplayName("run_analyzer unknown name → error")
    void runAnalyzer_unknownAnalyzer() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("run_analyzer", f, Map.of("analyzer", "HACK_ME"));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("UNKNOWN_ANALYZER");
    }

    // ── find_successful_samples ──────────────────────────────

    @Test
    @DisplayName("find_successful_samples trả hint placeholder")
    void findSuccessfulSamples_placeholder() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("find_successful_samples", f,
                Map.of("elementId", "task-A", "jobType", "payment-topic"));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data().get("hint")).asString().contains("Chưa implement");
    }

    // ── get_instance_state (negative + minimal) ─────────────

    @Test
    @DisplayName("get_instance_state instance ngoài scope → OUT_OF_SCOPE")
    void getInstanceState_outOfScope() {
        UUID inScope = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(inScope);

        var r = invoke("get_instance_state", f,
                Map.of("instanceId", UUID.randomUUID().toString()));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("OUT_OF_SCOPE");
    }

    @Test
    @DisplayName("get_instance_state instance không tồn tại → exists:false")
    void getInstanceState_notExists() {
        UUID pi = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(pi);

        var r = invoke("get_instance_state", f,
                Map.of("instanceId", pi.toString()));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("exists", false);
    }

    @Test
    @DisplayName("get_instance_state instance tồn tại → trả đầy đủ")
    void getInstanceState_fullData() {
        UUID pdId = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pdId, UUID.randomUUID());
        createActiveElement(pi, "task-A");
        createOpenIncident(pi);

        FailureEntity f = createFailureWithInstances(pi);

        var r = invoke("get_instance_state", f,
                Map.of("instanceId", pi.toString()));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("exists", true);
        assertThat(r.data()).containsEntry("status", "active");
        assertThat((List<?>) r.data().get("activeElements")).hasSize(1);
        assertThat((List<?>) r.data().get("openIncidents")).hasSize(1);
    }

    // ── get_job_history ──────────────────────────────────────

    @Test
    @DisplayName("get_job_history trả jobs của instance")
    void getJobHistory_returnsJobs() {
        UUID pi = UUID.randomUUID();
        createJobRecord(pi, "task-A", "payment-topic", "FAILED", "worker-1");

        FailureEntity f = createFailureWithInstances(pi);

        var r = invoke("get_job_history", f,
                Map.of("instanceId", pi.toString()));

        assertThat(r.isOk()).isTrue();
        List<?> jobs = (List<?>) r.data().get("jobs");
        assertThat(jobs).hasSize(1);
        @SuppressWarnings("unchecked")
        Map<String, Object> job = (Map<String, Object>) jobs.get(0);
        assertThat(job).containsEntry("elementId", "task-A").containsEntry("state", "FAILED");
    }

    // ── get_worker_logs (negative paths only) ───────────────

    @Test
    @DisplayName("get_worker_logs job record không tồn tại → JOB_RECORD_NOT_FOUND")
    void getWorkerLogs_jobNotFound() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("get_worker_logs", f, Map.of("jobKey", 999_999_999L));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data())
                .containsEntry("available", false)
                .containsEntry("reason", "JOB_RECORD_NOT_FOUND");
    }

    @Test
    @DisplayName("get_worker_logs job record không có worker → NO_WORKER_ASSIGNED")
    void getWorkerLogs_noWorker() {
        UUID pi = UUID.randomUUID();
        createJobRecord(pi, "task-A", "payment-topic", "FAILED", null);

        FailureEntity f = createFailureWithInstances(pi);
        Long jobKey = jdbc.queryForObject(
                "SELECT zeebe_job_key FROM job_records WHERE process_instance_id = ? LIMIT 1",
                Long.class, pi);

        var r = invoke("get_worker_logs", f, Map.of("jobKey", jobKey));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("reason", "NO_WORKER_ASSIGNED");
    }

    // ── get_worker_status ────────────────────────────────────

    @Test
    @DisplayName("get_worker_status worker không tồn tại → online:false")
    void getWorkerStatus_offline() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("get_worker_status", f,
                Map.of("workerId", "nonexistent-worker"));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("online", false);
    }
}