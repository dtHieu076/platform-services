package com.workflowplatform.core.selfhealing.tool;

import com.workflowplatform.core.identityaccess.bootstrap.AdminInitializer;
import com.workflowplatform.core.incident.service.IncidentService; 
import com.workflowplatform.core.integration.worker.ServiceMetricsAggregationWorker;
import com.workflowplatform.core.platform.security.crypto.ApiKeyCipher;
import com.workflowplatform.core.processinstance.service.ProcessInstanceCommandService;
import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.integration.notification.NotificationPort;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.ToolRegistry;
import com.workflowplatform.core.selfhealing.pipeline.detection.FailureDetector;
import com.workflowplatform.core.selfhealing.pipeline.recording.CatalogSuggestionWorker;
import com.workflowplatform.core.selfhealing.pipeline.recording.changeevent.ChangeEventRecorder;
import com.workflowplatform.core.selfhealing.pipeline.recording.statbucket.StatBucketRecorder;
import com.workflowplatform.core.selfhealing.pipeline.triage.FailureTriageWorker;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class InfraTestBase {

    static final PostgreSQLContainer<?> POSTGRES;

    static {
        POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("workflow_test")
                .withUsername("test")
                .withPassword("test");
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void overrideDataSource(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    // ── Mock hạ tầng — KHÔNG mock SpringAiModelAdapter ──
    @MockBean
    protected FailureDetector failureDetector;
    @MockBean
    protected FailureTriageWorker failureTriageWorker;
    @MockBean
    protected CatalogSuggestionWorker catalogSuggestionWorker;
    @MockBean
    protected ChangeEventRecorder changeEventRecorder;
    @MockBean
    protected StatBucketRecorder statBucketRecorder;
    @MockBean
    protected NotificationPort notificationPort;
    @MockBean
    protected ApiKeyCipher apiKeyCipher;
    @MockBean
    protected RedisConnectionFactory redisConnectionFactory;
    @MockBean
    protected ServiceMetricsAggregationWorker serviceMetricsAggregationWorker;
    @MockBean
    protected AdminInitializer adminInitializer;

    @MockBean
    protected IncidentService incidentService; 

    @MockBean
    protected ProcessInstanceCommandService instanceCommands;

    // ── Real beans ──
    @Autowired
    protected ToolRegistry registry;
    @Autowired
    protected FailureRepository failureRepo;
    @Autowired
    protected AgentSessionRepository sessionRepo;
    @Autowired
    protected ClockPort clock;
    @Autowired
    protected JdbcTemplate jdbc;

    protected UUID envId;
    private final AtomicLong keySeq = new AtomicLong(1_000_000L);

    @BeforeEach
    void baseSetup() {
        this.envId = UUID.randomUUID();
        keySeq.set(1_000_000L);

        jdbc.update("""
                INSERT INTO environments (id, name, display_name, is_production, created_at, updated_at)
                VALUES (?, ?, ?, false, now(), now())
                """, envId, "test-" + envId, "Test Env");

        jdbc.update("""
                INSERT INTO selfhealing_environment_configs (
                    id, environment_id, auto_approve_min_confidence, auto_approve_max_blast_radius,
                    max_attempts_per_failure, verification_window_seconds, allowed_actions,
                    redaction_enabled, redaction_rules, selfhealing_enabled, ai_enabled,
                    max_calls_per_minute, max_calls_per_day, autonomy_level,
                    registered_webhooks, created_at, updated_at)
                VALUES (?, ?, 0.800, 5, 3, 120,
                    '["retry_incident","update_variable","terminate_instance","move_token","call_webhook"]'::jsonb,
                    true, '[]'::jsonb, true, true, 20, 1000, 1, '[]'::jsonb, now(), now())
                """, UUID.randomUUID(), envId);
    }

    // ================================
    // FACTORY HELPERS (không đổi)
    // ================================

    protected long nextKey() {
        return keySeq.incrementAndGet();
    }

    protected FailureEntity createMinimalFailure() {
        return failureRepo.save(FailureEntity.createNew(
                envId, "fp-" + UUID.randomUUID(),
                FailureType.JOB_FAILED, FailureSeverity.HIGH,
                null, 1, "task-A", "payment-topic", "JOB_NO_RETRIES",
                "java.net.SocketTimeoutException: Read timed out",
                null, null, null, clock.now()));
    }

    protected FailureEntity createFailureWithInstances(UUID... instanceIds) {
        FailureEntity f = FailureEntity.createNew(
                envId, "fp-" + UUID.randomUUID(),
                FailureType.JOB_FAILED, FailureSeverity.HIGH,
                null, 1, "task-A", "payment-topic", "JOB_NO_RETRIES",
                "timeout", null, null, null, clock.now());
        for (UUID pi : instanceIds)
            f.addAffectedInstance(pi);
        return failureRepo.save(f);
    }

    protected FailureEntity createFailureWithInstances(
            UUID pi, FailureType type, FailureSeverity severity,
            UUID pdId, String elementId, String jobType,
            String errorCode, String message) {
        FailureEntity f = FailureEntity.createNew(
                envId, "fp-" + UUID.randomUUID(), type, severity,
                pdId, 1, elementId, jobType, errorCode, message,
                null, null, null, clock.now());
        f.addAffectedInstance(pi);
        return failureRepo.save(f);
    }

    protected UUID createProcessDefinition() {
        UUID pdId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO process_definitions
                (id, environment_id, bpmn_process_id, name, status, latest_version, created_at, updated_at)
                VALUES (?, ?, ?, 'Test Process', 'active', 1, now(), now())
                """, pdId, envId, "test-proc-" + pdId);
        return pdId;
    }

    protected UUID createProcessInstanceProjection(UUID pdId, UUID piId) {
        jdbc.update("""
                INSERT INTO process_instance_projection
                (id, environment_id, zeebe_process_instance_key, process_definition_id,
                 process_version, status, started_by_type, process_key,
                 created_at, updated_at, projected_at)
                VALUES (?, ?, ?, ?, 1, 'active', 'USER', ?, now(), now(), now())
                """, piId, envId, nextKey(), pdId, "bk-" + piId);
        return piId;
    }

    protected void createActiveElement(UUID piId, String elementId) {
        jdbc.update("""
                INSERT INTO element_instance_projection
                (id, process_instance_id, element_instance_key, element_id, element_type,
                 state, activated_at, projected_at)
                VALUES (?, ?, ?, ?, 'bpmn:ServiceTask', 'active', now(), now())
                """, UUID.randomUUID(), piId, nextKey(), elementId);
    }

    protected UUID createOpenIncident(UUID piId) {
        UUID incidentId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO incident_projection
                (id, zeebe_incident_key, process_instance_id, incident_type,
                 incident_message, status, retry_attempts,
                 environment_id, created_at, updated_at, projected_at)
                VALUES (?, ?, ?, 'JOB_NO_RETRIES', 'job failed', 'open', 0,
                        ?, now(), now(), now())
                """, incidentId, nextKey(), piId, envId);
        return incidentId;
    }

    protected void createJobRecord(UUID piId, String elementId, String topicName,
            String state, String workerId) {
        jdbc.update("""
                INSERT INTO job_records
                (id, zeebe_job_key, process_instance_id, element_id, topic_name, worker_id,
                 state, error_class, error_message, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'java.net.SocketTimeoutException',
                        'read timed out', now(), now())
                """, UUID.randomUUID(), nextKey(), piId, elementId, topicName, workerId, state);
    }

    protected AgentSessionEntity createSession(FailureEntity f) {
        AgentSessionEntity s = AgentSessionEntity.create(
                envId, f.getId(), "AGENT", "MANUAL",
                AutonomyLevel.L1,
                null, "openai", "gpt-4o-mini",
                Map.of(), clock.now());
        return sessionRepo.save(s);
    }

    // ================================
    // INVOKE HELPERS
    // ================================

    protected AgentTool.ToolContext buildContext(FailureEntity f, AgentSessionEntity session) {
        Set<UUID> scope = f.getAffectedInstanceIds() == null
                ? Set.of()
                : new HashSet<>(f.getAffectedInstanceIds());
        return new AgentTool.ToolContext(
                session, f, f.getEnvironmentId(),
                new AgentTool.Scope(scope), clock.now(), 1);
    }

    protected AgentTool.ToolResult invoke(String toolName, FailureEntity f, Map<String, Object> args) {
        return invoke(toolName, f, null, args);
    }

    protected AgentTool.ToolResult invoke(String toolName, FailureEntity f,
            AgentSessionEntity session, Map<String, Object> args) {
        AgentTool tool = registry.get(toolName);
        if (tool == null)
            throw new IllegalStateException("Tool not registered: " + toolName);
        return registry.safeExecute(tool, buildContext(f, session),
                args == null ? Map.of() : args);
    }
}