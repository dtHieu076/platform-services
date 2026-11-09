package com.workflowplatform.core.selfhealing.tool;

import com.workflowplatform.core.selfhealing.pipeline.agent.tool.ToolOutputFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test filter redact/truncate — KHÔNG cần Spring context.
 * Đây là pure function, unit test thuần.
 */
class ToolOutputFilterTest {

    private ToolOutputFilter filter;

    @BeforeEach
    void setUp() {
        filter = new ToolOutputFilter();
    }

    @Test
    @DisplayName("redact key nhạy cảm: password, token, apiKey")
    void redactsSensitiveKeys() {
        var input = Map.<String, Object>of(
                "password", "hunter2",
                "apiKey", "sk-xxx",
                "authorization", "Bearer abc",
                "username", "alice");

        var out = filter.redactMap(input);

        assertThat(out)
                .containsEntry("password", "[REDACTED]")
                .containsEntry("apiKey", "[REDACTED]")
                .containsEntry("authorization", "[REDACTED]")
                .containsEntry("username", "alice");
    }

    @Test
    @DisplayName("redact text: Bearer token, email, SĐT")
    void redactsText() {
        String raw = "User alice@example.com login with Bearer eyJhbGc.abc.xyz from 0912345678";
        String out = filter.redactText(raw);

        assertThat(out)
                .doesNotContain("alice@example.com")
                .doesNotContain("eyJhbGc.abc.xyz")
                .doesNotContain("0912345678")
                .contains("[REDACTED]");
    }

    @Test
    @DisplayName("redact nested map/list")
    void redactsNested() {
        var input = Map.<String, Object>of(
                "config", Map.of("password", "secret", "name", "app"),
                "users", List.of(Map.of("token", "abc123")));

        var out = filter.redactMap(input);

        @SuppressWarnings("unchecked")
        Map<String, Object> cfg = (Map<String, Object>) out.get("config");
        assertThat(cfg)
                .containsEntry("password", "[REDACTED]")
                .containsEntry("name", "app");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> users = (List<Map<String, Object>>) out.get("users");
        assertThat(users.get(0)).containsEntry("token", "[REDACTED]");
    }

    @Test
    @DisplayName("truncate khi vượt maxResultChars")
    void truncatesLargeResult() {
        var toolSpec = com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool.ToolSpec.of(
                "test_tool", "desc",
                com.workflowplatform.core.selfhealing.domain.enums.ToolKind.READ,
                com.workflowplatform.core.selfhealing.domain.enums.RiskTier.LOW,
                java.util.Set.of(), false, 5,
                50); // maxResultChars = 50

        var toolResult = com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool.ToolResult.ok(
                Map.of("longKey", "x".repeat(500)), null);

        var out = filter.apply(toolResult, toolSpec, null);

        assertThat(out).containsEntry("_truncated", true);
        assertThat(out).containsKey("_originalLength");
    }
}