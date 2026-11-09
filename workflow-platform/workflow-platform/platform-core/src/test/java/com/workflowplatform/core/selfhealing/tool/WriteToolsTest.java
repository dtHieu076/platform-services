package com.workflowplatform.core.selfhealing.tool;

import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Test WRITE tool. Mock các command service để không thao tác Zeebe thật.
 */
class WriteToolsTest extends ToolTestBase {

    // ── retry_incident ───────────────────────────────────────

    @Test
    @DisplayName("retry_incident retry incident open trong scope")
    void retryIncident_happyPath() {
        UUID pdId = createProcessDefinition();
        UUID pi = createProcessInstanceProjection(pdId, UUID.randomUUID());
        createOpenIncident(pi);

        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSession(f);

        var r = invoke("retry_incident", f, s,
                Map.of("instanceId", pi.toString(), "rationale", "test retry"));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("retried", 1).containsEntry("total", 1);
        verify(incidentService, times(1)).retry( 
                eq(envId), any(), any(), any());
    }

    @Test
    @DisplayName("retry_incident không có incident open → retried:0")
    void retryIncident_noOpenIncident() {
        UUID pi = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSession(f);

        var r = invoke("retry_incident", f, s,
                Map.of("instanceId", pi.toString(), "rationale", "test"));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("retried", 0).containsEntry("total", 1);
        verifyNoInteractions(incidentService); 
    }

    @Test
    @DisplayName("retry_incident instance ngoài scope → OUT_OF_SCOPE")
    void retryIncident_outOfScope() {
        FailureEntity f = createFailureWithInstances(UUID.randomUUID());
        AgentSessionEntity s = createSession(f);

        var r = invoke("retry_incident", f, s,
                Map.of("instanceId", UUID.randomUUID().toString()));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("OUT_OF_SCOPE");
    }

    @Test
    @DisplayName("retry_incident failure không có instance → EMPTY_SCOPE")
    void retryIncident_emptyScope() {
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSession(f);

        var r = invoke("retry_incident", f, s, Map.of());

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("EMPTY_SCOPE");
    }

    // ── update_variable ──────────────────────────────────────

    @Test
    @DisplayName("update_variable thiếu instanceId → error")
    void updateVariable_missingInstanceId() {
        FailureEntity f = createFailureWithInstances(UUID.randomUUID());
        AgentSessionEntity s = createSession(f);

        var r = invoke("update_variable", f, s,
                Map.of("variableName", "x", "value", 1));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("INSTANCE_ID_REQUIRED");
    }

    @Test
    @DisplayName("update_variable thiếu variableName → error")
    void updateVariable_missingVariableName() {
        UUID pi = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSession(f);

        var r = invoke("update_variable", f, s,
                Map.of("instanceId", pi.toString(), "value", 1));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("VARIABLE_NAME_REQUIRED");
    }

    @Test
    @DisplayName("update_variable happy path gọi command")
    void updateVariable_happyPath() {
        UUID pi = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSession(f);

        var r = invoke("update_variable", f, s, Map.of(
                "instanceId", pi.toString(),
                "variableName", "retryCount",
                "value", 3,
                "rationale", "test"));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data())
                .containsEntry("variableName", "retryCount")
                .containsEntry("after", "3");
        verify(instanceCommands, times(1))
                .updateVariable(eq(envId), eq(pi), any(), any());
    }

    // ── terminate_instance ───────────────────────────────────

    @Test
    @DisplayName("terminate_instance happy path")
    void terminateInstance_happyPath() {
        UUID pi = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSession(f);

        var r = invoke("terminate_instance", f, s,
                Map.of("instanceId", pi.toString(), "rationale", "test"));

        assertThat(r.isOk()).isTrue();
        assertThat(r.data()).containsEntry("status", "terminated");
        verify(instanceCommands, times(1))
                .terminate(eq(envId), eq(pi), any(), any());
    }

    @Test
    @DisplayName("terminate_instance ngoài scope → OUT_OF_SCOPE")
    void terminateInstance_outOfScope() {
        FailureEntity f = createFailureWithInstances(UUID.randomUUID());
        AgentSessionEntity s = createSession(f);

        var r = invoke("terminate_instance", f, s,
                Map.of("instanceId", UUID.randomUUID().toString()));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("OUT_OF_SCOPE");
    }

    // ── move_token ───────────────────────────────────────────

    @Test
    @DisplayName("move_token thiếu elementKey → error")
    void moveToken_missingArgs() {
        UUID pi = UUID.randomUUID();
        FailureEntity f = createFailureWithInstances(pi);
        AgentSessionEntity s = createSession(f);

        var r = invoke("move_token", f, s,
                Map.of("instanceId", pi.toString(), "toElementId", "task-B"));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("MISSING_ARGS");
    }

    // ── call_webhook ─────────────────────────────────────────

    @Test
    @DisplayName("call_webhook webhookId không có → WEBHOOK_NOT_REGISTERED")
    void callWebhook_notRegistered() {
        FailureEntity f = createMinimalFailure();
        AgentSessionEntity s = createSession(f);

        var r = invoke("call_webhook", f, s,
                Map.of("webhookId", "wh-unknown"));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("WEBHOOK_NOT_REGISTERED");
    }
}