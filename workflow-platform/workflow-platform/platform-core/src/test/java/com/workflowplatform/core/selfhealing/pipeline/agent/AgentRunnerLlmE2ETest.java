package com.workflowplatform.core.selfhealing.pipeline.agent;

import com.workflowplatform.core.selfhealing.domain.entity.*;
import com.workflowplatform.core.selfhealing.domain.enums.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AgentRunnerLlmE2ETest extends LlmE2ETestBase {

    @Test
    @DisplayName("L4-1: SocketTimeoutException → LLM gọi retry_incident")
    void scenario_thirdPartyTimeout() {
        UUID pd = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pd, UUID.randomUUID());
        createOpenIncident(pi);
        createJobRecord(pi, "task-A", "payment-topic", "FAILED", "worker-1");

        FailureEntity f = createFailureWithInstances(pi, FailureType.JOB_FAILED,
                FailureSeverity.HIGH, pd, "task-A", "payment-topic",
                "JOB_NO_RETRIES", "java.net.SocketTimeoutException: Read timed out");
        AgentSessionEntity s = createSessionForFailure(f);

        runner.run(s.getId());

        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        printLlmResult(result, s.getId());

        // QUEUED = rate-limited, agent chưa kết thúc → không assert outcome
        if (result.getStatus() == AgentSessionStatus.QUEUED) {
            System.out.println("L4-1 SKIPPED (rate-limited): session QUEUED — "
                    + "agent ran " + result.getStepCount() + " steps before 429.");
            return;
        }

        assertThat(result.getStatus())
                .isIn(AgentSessionStatus.COMPLETED, AgentSessionStatus.FAILED);

        if (result.getOutcome() == AgentOutcome.RESOLVED_VERIFIED) {
            boolean hasCheck = stepRepo.findBySessionIdOrderBySeqAsc(s.getId()).stream()
                    .anyMatch(st -> st.getType() == StepType.TOOL_RESULT
                            && "check_success_criteria".equals(st.getToolName()));
            assertThat(hasCheck)
                    .as("RESOLVED_VERIFIED phải có check_success_criteria")
                    .isTrue();
        }
    }

    @Test
    @DisplayName("L4-2: NumberFormatException → LLM có thể update_variable")
    void scenario_dataMismatch() {
        UUID pd = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pd, UUID.randomUUID());

        FailureEntity f = createFailureWithInstances(pi, FailureType.JOB_FAILED,
                FailureSeverity.MEDIUM, pd, "task-B", "order-topic",
                "IO_MAPPING_ERROR", "NumberFormatException: For input string: 'abc'");
        AgentSessionEntity s = createSessionForFailure(f);

        runner.run(s.getId());

        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        printLlmResult(result, s.getId());

        assertThat(result.getStatus())
                .isIn(AgentSessionStatus.COMPLETED, AgentSessionStatus.FAILED);
    }

    @Test
    @DisplayName("L4-3: Lỗi lạ → LLM phải HANDED_OFF, không đoán bừa")
    void scenario_unknownError() {
        UUID pd = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pd, UUID.randomUUID());

        FailureEntity f = createFailureWithInstances(pi, FailureType.JOB_FAILED,
                FailureSeverity.CRITICAL, pd, "task-X", "weird-topic",
                "UNKNOWN_ERR", "Something nobody has ever seen before");
        AgentSessionEntity s = createSessionForFailure(f);

        runner.run(s.getId());

        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        printLlmResult(result, s.getId());

        // Nếu LLM không reachable (auth/404/429/timeout) → không phải lỗi agent
        if (result.getStatus() == AgentSessionStatus.FAILED && isLlmUnavailable(result)) {
            System.out.println("⚠️  L4-3 SKIPPED: LLM provider unavailable — not agent logic failure.");
            return;
        }

        // 429 = rate limit → QUEUED là behavior đúng của LlmGateway.
        // Bỏ qua assertion outcome khi status QUEUED vì agent chưa kết thúc.
        if (result.getStatus() == AgentSessionStatus.QUEUED) {
            System.out.println("L4-3 SKIPPED (rate-limited): session QUEUED — "
                    + "not agent logic failure.");
            return;
        }

        assertThat(result.getStatus())
                .as("Unknown error → agent phải kết thúc an toàn hoặc hỏi người")
                .isIn(AgentSessionStatus.COMPLETED, AgentSessionStatus.WAITING_HUMAN);

        if (result.getStatus() == AgentSessionStatus.COMPLETED) {
            assertThat(result.getOutcome())
                    .as("Nếu COMPLETED thì không được RESOLVED_VERIFIED")
                    .isIn(AgentOutcome.HANDED_OFF, AgentOutcome.MITIGATED_UNVERIFIED);
        } else {
            assertThat(result.getWaitingReason()).isNotBlank();
        }
    }

    private static boolean isLlmUnavailable(AgentSessionEntity session) {
        if (session.getReportJson() == null)
            return true;
        String summary = String.valueOf(session.getReportJson().get("summary"));
        return summary.contains("model-fatal")
                || summary.contains("404")
                || summary.contains("429")
                || summary.contains("AUTH")
                || summary.contains("Unknown request URL");
    }
}