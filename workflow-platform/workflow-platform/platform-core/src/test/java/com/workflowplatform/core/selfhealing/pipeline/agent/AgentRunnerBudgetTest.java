package com.workflowplatform.core.selfhealing.pipeline.agent;

import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.AgentModelPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class AgentRunnerBudgetTest extends AgentRunnerTestBase {

    private static final int DEFAULT_MAX_STEPS = 25;
    private static final int DEFAULT_MAX_WRITES = 5;
    private static final int DEFAULT_MAX_TRANSIENT = 3;

    @BeforeEach
    void resetBudgets() {
        // Reset về default để tránh leak giữa các test / class
        ReflectionTestUtils.setField(runner, "maxSteps", DEFAULT_MAX_STEPS);
        ReflectionTestUtils.setField(runner, "maxWrites", DEFAULT_MAX_WRITES);
        ReflectionTestUtils.setField(runner, "maxTransient", DEFAULT_MAX_TRANSIENT);
    }

    @AfterEach
    void cleanupBudgets() {
        // Đảm bảo reset sau khi test kết thúc
        ReflectionTestUtils.setField(runner, "maxSteps", DEFAULT_MAX_STEPS);
        ReflectionTestUtils.setField(runner, "maxWrites", DEFAULT_MAX_WRITES);
        ReflectionTestUtils.setField(runner, "maxTransient", DEFAULT_MAX_TRANSIENT);
    }

    @Test
    @DisplayName("Vượt max steps → forceFinish HANDED_OFF với MAX_STEPS_REACHED")
    void forceFinish_whenMaxStepsReached() {
        // ── Arrange ──
        ReflectionTestUtils.setField(runner, "maxSteps", 3);

        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        // Model liên tục gọi write_note (CONTROL, không tăng writeCount)
        // Mỗi turn: MODEL_TURN + SYSTEM_NOTE = 2 step
        scriptModel(
                turnWithTool("write_note", Map.of("text", "thinking 1")),
                turnWithTool("write_note", Map.of("text", "thinking 2")),
                turnWithTool("write_note", Map.of("text", "thinking 3")),
                turnWithTool("write_note", Map.of("text", "thinking 4")) // safety margin
        );

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.COMPLETED);
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.HANDED_OFF);
        assertThat(result.getStepCount()).isGreaterThanOrEqualTo(3);
        assertThat(String.valueOf(result.getReportJson().get("summary")))
                .contains("MAX_STEPS_REACHED");
    }

    @Test
    @DisplayName("Vượt max writes → forceFinish HANDED_OFF với MAX_WRITES_REACHED")
    void forceFinish_whenMaxWritesReached() {
        // ── Arrange ──
        ReflectionTestUtils.setField(runner, "maxWrites", 2);

        UUID pd = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pd, UUID.randomUUID());
        createOpenIncident(pi);

        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSessionForFailure(f);

        // Model gọi retry_incident 3 lần (AUTO → writeCount tăng dần)
        scriptModel(
                turnWithTool("retry_incident", Map.of(
                        "instanceId", pi.toString(), "rationale", "test 1")),
                turnWithTool("retry_incident", Map.of(
                        "instanceId", pi.toString(), "rationale", "test 2")),
                turnWithTool("retry_incident", Map.of(
                        "instanceId", pi.toString(), "rationale", "test 3")));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.COMPLETED);
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.HANDED_OFF);
        assertThat(result.getWriteCount()).isEqualTo(2); // đúng maxWrites
        assertThat(String.valueOf(result.getReportJson().get("summary")))
                .contains("MAX_WRITES_REACHED");
    }

    @Test
    @DisplayName("2 lần liên tiếp không gọi tool (text only) → forceFinish NO_TOOL_CALLS")
    void forceFinish_whenNoToolCallsTwice() {
        // ── Arrange ──
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        // Model chỉ trả text, không tool call
        scriptModel(
                turnWithText("Tôi đang suy nghĩ..."),
                turnWithText("Vẫn đang suy nghĩ..."),
                turnWithText("Thêm một lần nữa..."));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.COMPLETED);
        assertThat(result.getOutcome()).isEqualTo(AgentOutcome.HANDED_OFF);
        assertThat(result.getStrikes()).isGreaterThanOrEqualTo(2);
        assertThat(String.valueOf(result.getReportJson().get("summary")))
                .contains("NO_TOOL_CALLS");
    }

    @Test
    @DisplayName("Model throw transient (TIMEOUT) → retryLater QUEUED với backoff")
    void transientError_schedulesRetry() {
        // ── Arrange ──
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        when(springAiModelAdapter.chat(any()))
                .thenThrow(new AgentModelPort.ModelException(
                        AgentModelPort.ModelException.Kind.TIMEOUT,
                        "read timeout", null));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.QUEUED);
        assertThat(result.getTransientFailures()).isEqualTo(1);
        assertThat(result.getResumeAt()).isNotNull();
        assertThat(result.getWaitingReason()).contains("model-transient");
        assertThat(result.getWaitingReason()).contains("TIMEOUT");
        // Lease cleared để runner khác có thể pickup lại
        assertThat(result.getLeaseOwner()).isNull();
        assertThat(result.getLeaseUntil()).isNull();
    }

    @Test
    @DisplayName("Model throw non-transient (AUTH) → fail ngay, không retry")
    void nonTransientError_failsImmediately() {
        // ── Arrange ──
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        when(springAiModelAdapter.chat(any()))
                .thenThrow(new AgentModelPort.ModelException(
                        AgentModelPort.ModelException.Kind.AUTH,
                        "invalid api key", null));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.FAILED);
        assertThat(result.getTransientFailures()).isEqualTo(0);
        assertThat(result.getEndedAt()).isNotNull();

        // Failure được project sang ESCALATED
        assertThat(failureRepo.findById(f.getId()).orElseThrow().getStatus())
                .isEqualTo(FailureStatus.ESCALATED);
    }

    @Test
    @DisplayName("Vượt max transient → fail, không retry thêm")
    void transientError_whenExceedsMax_failsSession() {
        // ── Arrange ──
        ReflectionTestUtils.setField(runner, "maxTransient", 2);

        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSessionForFailure(f);

        // Set sẵn transientFailures = 2 (đã chạm ngưỡng trước khi gọi)
        s.setTransientFailures(2);
        sessionRepo.save(s);

        when(springAiModelAdapter.chat(any()))
                .thenThrow(new AgentModelPort.ModelException(
                        AgentModelPort.ModelException.Kind.PROVIDER_5XX,
                        "provider down", null));

        // ── Act ──
        runner.run(s.getId());

        // ── Assert ──
        AgentSessionEntity result = sessionRepo.findById(s.getId()).orElseThrow();
        // transientFailures = 2, maxTransient = 2 → 2 < 2 = false → fail
        assertThat(result.getStatus()).isEqualTo(AgentSessionStatus.FAILED);
        assertThat(result.getTransientFailures()).isEqualTo(2); // không tăng thêm
    }
}