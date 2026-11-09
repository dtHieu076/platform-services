package com.workflowplatform.core.selfhealing.pipeline.agent;

import com.workflowplatform.core.platform.security.crypto.ApiKeyCipher;
import com.workflowplatform.core.selfhealing.domain.entity.*;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.*;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.selfhealing.tool.InfraTestBase;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@EnabledIfEnvironmentVariable(named = "LLM_E2E_ENABLED", matches = "true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Sql(scripts = "classpath:db/test-cleanup.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public abstract class LlmE2ETestBase extends InfraTestBase {

    @Autowired
    protected LlmProviderConfigRepository providerRepo;
    @Autowired
    protected LlmProviderResolver resolver;
    @Autowired
    protected ApiKeyCipher cipher;
    @Autowired
    protected AgentRunner runner;
    @Autowired
    protected AgentStepRepository stepRepo;

    @BeforeEach
    void seedLlmProvider() {
        // 1. Lấy API key từ biến môi trường GROQ_API_KEY
        String apiKey = System.getenv("GROQ_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Set env GROQ_API_KEY. Also LLM_E2E_ENABLED=true to enable.");
        }

        // 2. Stub cipher (giữ nguyên như cũ)
        when(cipher.encrypt(anyString())).thenAnswer(i -> "ENC|" + i.getArgument(0));
        when(cipher.decrypt(anyString())).thenAnswer(i -> {
            String v = i.getArgument(0);
            return v.startsWith("ENC|") ? v.substring(4) : v;
        });

        // 3. Cập nhật env config (giữ nguyên)
        jdbc.update(
                """
                        UPDATE selfhealing_environment_configs
                        SET allowed_actions = '["retry_incident","update_variable","terminate_instance","move_token","call_webhook"]'::jsonb
                        WHERE environment_id = ?
                        """,
                envId);

        // 4. Default model — dùng model Groq đang active (xem console.groq.com/docs/models)
        String model = System.getenv().getOrDefault("LLM_E2E_MODEL", "openai/gpt-oss-120b");

        // 5. Tạo cấu hình provider trỏ đến Groq
        var cfg = LlmProviderConfigEntity.create(
                envId,
                "Groq E2E",
                "openai-compatible",
                "https://api.groq.com/openai",
                model,
                cipher.encrypt(apiKey),
                "gsk_...",
                60_000,
                new BigDecimal("0.2"),
                4000,
                true, true, null,
                clock.now());

        cfg.setActive(true);
        providerRepo.save(cfg);
        resolver.evict(envId);
    }

    @AfterEach
    void throttleBetweenTests() {
        // Groq free tier: 8000 TPM (tokens per MINUTE). Mỗi test dùng 5-15k tokens
        // → cần chờ ~60-90s để cửa sổ TPM reset. Test 2 chạy sát test 1 dễ 429.
        try {
            Thread.sleep(75_000); // 75s ~= 1 TPM window + margin
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Tạo session cho L4 — phải trigger qua runner thật
    protected AgentSessionEntity createSessionForFailure(FailureEntity f) {
        AgentSessionEntity s = AgentSessionEntity.create(
                f.getEnvironmentId(), f.getId(),
                "AGENT", "MANUAL",
                AutonomyLevel.L1,
                providerRepo.findFirstByEnvironmentIdAndActiveTrueAndDeletedAtIsNull(envId)
                        .map(LlmProviderConfigEntity::getId).orElse(null),
                "openai", System.getenv().getOrDefault("LLM_E2E_MODEL", "openai/gpt-oss-120b"),
                Map.of(), clock.now());
        s.setStatus(AgentSessionStatus.RUNNING);
        s.setStartedAt(clock.now());
        s.setLeaseOwner("test-runner");
        s.setLeaseUntil(clock.now().plusSeconds(300));
        return sessionRepo.save(s);
    }

    protected void printLlmResult(AgentSessionEntity result, UUID sessionId) {
        List<AgentStepEntity> steps = stepRepo.findBySessionIdOrderBySeqAsc(sessionId);
        System.out.println("\n===== L4 RESULT =====");
        System.out.println("Status:   " + result.getStatus());
        System.out.println("Outcome:  " + result.getOutcome());
        System.out.println("Steps:    " + result.getStepCount());
        System.out.println("Tokens:   " + result.getTokensPrompt() + " / " + result.getTokensCompletion());
        System.out.println("Duration: " + (result.getEndedAt() == null
                ? "N/A (status=" + result.getStatus() + ")"
                : java.time.Duration.between(result.getStartedAt(), result.getEndedAt())));
        System.out.println("\nTools called:");
        steps.stream()
                .filter(st -> st.getType() == StepType.TOOL_RESULT)
                .forEach(st -> System.out.println("  → " + st.getToolName()
                        + " [" + st.getPolicyDecision() + "]"));
        System.out.println("\nReport summary:");
        if (result.getReportJson() != null) {
            System.out.println("  " + result.getReportJson().get("summary"));
        }
        System.out.println("=====================\n");
    }
}