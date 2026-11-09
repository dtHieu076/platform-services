package com.workflowplatform.core.selfhealing.pipeline.agent;

import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.AgentStepEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AgentRunnerFinishGateTest extends AgentRunnerTestBase {

    @Test
    @DisplayName("Finish bị reject: RESOLVED_VERIFIED nhưng không có check_success_criteria sau write")
    void finishRejected_whenNoCheckAfterWrite() {
        // ── Arrange: retry (write) → finish NGAY (không check) → check → finish lại
        UUID pd = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pd, UUID.randomUUID());
        createOpenIncident(pi);

        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSessionForFailure(f);

        scriptModel(
                // Turn 1: write (retry_incident)
                turnWithTool("retry_incident", Map.of(
                        "instanceId", pi.toString(),
                        "rationale", "test")),

                // Turn 2: finish RESOLVED_VERIFIED ngay — chưa check → PHẢI BỊ REJECT
                turnWithTool("finish", Map.of(
                        "outcome", "RESOLVED_VERIFIED",
                        "summary", "x",
                        "rootCause", Map.of("summary", "y", "evidenceRefs", List.of()))),

                // Turn 3: model thấy reject → gọi check
                turnWithTool("check_success_criteria", Map.of(
                        "criteria", List.of(Map.of(
                                "type", "NO_RECURRENCE",
                                "args", Map.of("fingerprint", "no-such-fp-999"))))),

                // Turn 4: finish lại — lần này pass
                turnWithTool("finish", Map.of(
                        "outcome", "RESOLVED_VERIFIED",
                        "summary", "retried and verified",
                        "rootCause", Map.of("summary", "y", "evidenceRefs", List.of()))));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        List<AgentStepEntity> steps = stepRepo.findBySessionIdOrderBySeqAsc(s.getId());

        // Phải có ít nhất 1 SYSTEM_NOTE "Finish rejected"
        List<AgentStepEntity> rejections = steps.stream()
                .filter(st -> st.getType() == StepType.SYSTEM_NOTE)
                .filter(st -> st.getContent() != null
                        && st.getContent().contains("Finish rejected"))
                .toList();

        assertThat(rejections).hasSize(1);
        assertThat(rejections.get(0).getContent())
                .contains("no_criteria_check_performed");

        // Session vẫn COMPLETED (sau khi check + finish lại)
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.COMPLETED);
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.RESOLVED_VERIFIED);
        assertThat(result.getFinishRejections()).isEqualTo(1);
    }

    @Test
    @DisplayName("Finish reject 2 lần liên tiếp → forceFinish HANDED_OFF")
    void forceFinish_whenTwoConsecutiveRejections() {
        // ── Arrange: model finish 3 lần liên tiếp, không check gì cả
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        scriptModel(
                turnWithTool("finish", Map.of(
                        "outcome", "RESOLVED_VERIFIED",
                        "summary", "x",
                        "rootCause", Map.of("summary", "y", "evidenceRefs", List.of()))),
                turnWithTool("finish", Map.of(
                        "outcome", "RESOLVED_VERIFIED",
                        "summary", "x",
                        "rootCause", Map.of("summary", "y", "evidenceRefs", List.of()))),
                turnWithTool("finish", Map.of(
                        "outcome", "RESOLVED_VERIFIED",
                        "summary", "x",
                        "rootCause", Map.of("summary", "y", "evidenceRefs", List.of()))));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.COMPLETED);
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.HANDED_OFF);
        assertThat(result.getFinishRejections()).isGreaterThanOrEqualTo(2);

        // Report phải ghi lý do
        assertThat(result.getReportJson()).isNotNull();
        assertThat(String.valueOf(result.getReportJson().get("summary")))
                .contains("FINISH_REJECTED_TWICE");
    }

    @Test
    @DisplayName("Finish reject vì criteria có UNKNOWN — không được coi là PASS")
    void finishRejected_whenCriteriaHasUnknown() {
        // ── Arrange: check với WORKER_HEALTHY nhưng workerId không tồn tại → UNKNOWN
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        scriptModel(
                turnWithTool("check_success_criteria", Map.of(
                        "criteria", List.of(Map.of(
                                "type", "WORKER_HEALTHY",
                                "args", Map.of("workerId", "worker-không-tồn-tại"))))),

                turnWithTool("finish", Map.of(
                        "outcome", "RESOLVED_VERIFIED",
                        "summary", "x",
                        "rootCause", Map.of("summary", "y", "evidenceRefs", List.of()))),

                // Model thấy reject và chuyển sang HANDED_OFF
                turnWithTool("finish", Map.of(
                        "outcome", "HANDED_OFF",
                        "summary", "Không verify được",
                        "rootCause", Map.of("summary", "y", "evidenceRefs", List.of()))));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        List<AgentStepEntity> steps = stepRepo.findBySessionIdOrderBySeqAsc(s.getId());

        // Phải có rejection vì criteria not all pass (WORKER_HEALTHY UNKNOWN → allPass=false)
        List<AgentStepEntity> rejections = steps.stream()
                .filter(st -> st.getType() == StepType.SYSTEM_NOTE)
                .filter(st -> st.getContent() != null
                        && st.getContent().contains("Finish rejected"))
                .toList();

        assertThat(rejections).isNotEmpty();
        assertThat(rejections.get(0).getContent())
                .containsAnyOf("criteria_not_all_pass", "criteria_unknown_outcome");

        // Cuối cùng là HANDED_OFF
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.HANDED_OFF);
    }
}