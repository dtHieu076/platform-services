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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class AgentRunnerHappyPathTest extends AgentRunnerTestBase {

    @Test
    @DisplayName("Agent: overview → retry → check_success_criteria → finish RESOLVED_VERIFIED")
    void happyPath_retryThenVerifyThenFinish() {
        UUID pd = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pd, UUID.randomUUID());
        createOpenIncident(pi);

        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSessionForFailure(f);

        scriptModel(
                turnWithTool("get_failure_overview", Map.of()),

                turnWithTool("retry_incident", Map.of(
                        "instanceId", pi.toString(),
                        "rationale", "retry payment gateway")),

                turnWithTool("check_success_criteria", Map.of(
                        "criteria", List.of(Map.of(
                                "type", "NO_RECURRENCE",
                                "args", Map.of(
                                        "fingerprint", "no-such-fingerprint-999",
                                        "windowMinutes", 30))))),

                turnWithTool("finish", Map.of(
                        "outcome", "RESOLVED_VERIFIED",
                        "summary", "Đã retry payment gateway và xác nhận không tái phát",
                        "rootCause", Map.of(
                                "summary", "3rd party timeout tạm thời",
                                "evidenceRefs", List.of()))));

        runner.run(s.getId());

        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.COMPLETED);
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.RESOLVED_VERIFIED);
        assertThat(result.getEndedAt()).isNotNull();

        List<AgentStepEntity> steps = stepRepo.findBySessionIdOrderBySeqAsc(s.getId());
        List<String> toolNames = steps.stream()
                .filter(st -> st.getType() == StepType.TOOL_RESULT)
                .map(AgentStepEntity::getToolName)
                .toList();
        assertThat(toolNames).containsExactly(
                "get_failure_overview",
                "retry_incident",
                "check_success_criteria");

        AgentStepEntity retryStep = steps.stream()
                .filter(st -> "retry_incident".equals(st.getToolName()))
                .findFirst().orElseThrow();
        assertThat(retryStep.getPolicyDecision()).isEqualTo("AUTO");

        verify(incidentService, times(1)).retry(eq(envId), any(), any(), any()); 

        assertThat(failureRepo.findById(f.getId()).orElseThrow().getStatus())
                .isEqualTo(FailureStatus.RESOLVED);
    }

    @Test
    @DisplayName("Agent: HANDED_OFF outcome — FinishGate chấp nhận, không cần check")
    void handedOff_skipsFinishGate() {
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        scriptModel(
                turnWithTool("get_failure_overview", Map.of()),
                turnWithTool("finish", Map.of(
                        "outcome", "HANDED_OFF",
                        "summary", "Cần người xử lý vì thiếu context",
                        "rootCause", Map.of(
                                "summary", "Không đủ dữ liệu",
                                "evidenceRefs", List.of()),
                        "followUp", List.of("Liên hệ team payment để điều tra"))));

        runner.run(s.getId());

        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.COMPLETED);
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.HANDED_OFF);

        assertThat(failureRepo.findById(f.getId()).orElseThrow().getStatus())
                .isEqualTo(FailureStatus.ESCALATED);
    }
}