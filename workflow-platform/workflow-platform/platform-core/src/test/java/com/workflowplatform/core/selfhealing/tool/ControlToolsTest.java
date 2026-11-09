package com.workflowplatform.core.selfhealing.tool;

import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.security.ActorContextPort;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ControlToolsTest extends ToolTestBase {

    @MockBean
    CachePort cachePort;
    @MockBean
    ActorContextPort actorContextPort;

    // ── wait_and_check ───────────────────────────────────────

    @Test
    @DisplayName("wait_and_check clamp seconds min 1, KHÔNG clamp max (runner làm)")
    void waitAndCheck_clamps() {
        FailureEntity f = createMinimalFailure();

        // Tool clamp MIN = 1
        var below = (AgentTool.Directive.Wait) invoke("wait_and_check", f, Map.of("seconds", 0)).directive();
        assertThat(below.seconds()).isEqualTo(1);

        // Tool KHÔNG clamp MAX — trả nguyên giá trị
        var above = (AgentTool.Directive.Wait) invoke("wait_and_check", f, Map.of("seconds", 99999)).directive();
        assertThat(above.seconds()).isEqualTo(99999); // ← SỬA: 600 → 99999

        // Giá trị bình thường pass qua
        var normal = (AgentTool.Directive.Wait) invoke("wait_and_check", f,
                Map.of("seconds", 30, "check", "wait for incident close")).directive();
        assertThat(normal.seconds()).isEqualTo(30);
        assertThat(normal.check()).isEqualTo("wait for incident close");
    }

    // ── ask_human ────────────────────────────────────────────

    @Test
    @DisplayName("ask_human trả Directive.Ask với question + options")
    void askHuman_returnsAskDirective() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("ask_human", f, Map.of(
                "question", "Gateway đã recover chưa?",
                "options", java.util.List.of("Rồi", "Chưa")));

        assertThat(r.isOk()).isTrue();
        var ask = (AgentTool.Directive.Ask) r.directive();
        assertThat(ask.question()).isEqualTo("Gateway đã recover chưa?");
        assertThat(ask.options()).containsExactly("Rồi", "Chưa");
    }

    @Test
    @DisplayName("ask_human thiếu question → error")
    void askHuman_missingQuestion() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("ask_human", f, Map.of());

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("QUESTION_REQUIRED");
    }

    // ── write_note ───────────────────────────────────────────

    @Test
    @DisplayName("write_note trả Directive.Note")
    void writeNote_returnsNoteDirective() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("write_note", f, Map.of("text", "hypothesis: 3rd party down"));

        assertThat(r.isOk()).isTrue();
        var note = (AgentTool.Directive.Note) r.directive();
        assertThat(note.text()).isEqualTo("hypothesis: 3rd party down");
    }

    @Test
    @DisplayName("write_note thiếu text → error")
    void writeNote_missingText() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("write_note", f, Map.of());

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("TEXT_REQUIRED");
    }

    // ── finish ───────────────────────────────────────────────

    @Test
    @DisplayName("finish outcome hợp lệ → Directive.Finish với AgentReport")
    void finish_validOutcome() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("finish", f, Map.of(
                "outcome", "HANDED_OFF",
                "summary", "Cần người xử lý",
                "rootCause", Map.of(
                        "summary", "3rd party timeout",
                        "evidenceRefs", java.util.List.of()),
                "followUp", java.util.List.of("Liên hệ payment team")));

        assertThat(r.isOk()).isTrue();
        var fin = (AgentTool.Directive.Finish) r.directive();
        assertThat(fin.report().outcome().name()).isEqualTo("HANDED_OFF");
        assertThat(fin.report().summary()).isEqualTo("Cần người xử lý");
        assertThat(fin.report().followUp()).containsExactly("Liên hệ payment team");
    }

    @Test
    @DisplayName("finish outcome sai → INVALID_OUTCOME")
    void finish_invalidOutcome() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("finish", f, Map.of("outcome", "FIXED", "summary", "x"));

        assertThat(r.isOk()).isFalse();
        assertThat(r.error()).contains("INVALID_OUTCOME");
    }

    @Test
    @DisplayName("finish RESOLVED_VERIFIED có verification array → allPass=true nếu toàn PASS")
    void finish_withVerification() {
        FailureEntity f = createMinimalFailure();

        var r = invoke("finish", f, Map.of(
                "outcome", "RESOLVED_VERIFIED",
                "summary", "Đã retry và verify",
                "verification", java.util.List.of(
                        Map.of("type", "INCIDENT_CLOSED", "outcome", "PASS"),
                        Map.of("type", "NO_RECURRENCE", "outcome", "PASS"))));

        assertThat(r.isOk()).isTrue();
        var fin = (AgentTool.Directive.Finish) r.directive();
        assertThat(fin.report().verification().allPass()).isTrue();
        assertThat(fin.report().verification().criteria()).hasSize(2);
    }
}