package com.workflowplatform.core.selfhealing.pipeline.agent;

import com.workflowplatform.core.selfhealing.config.SelfHealingProperties;
import com.workflowplatform.core.selfhealing.domain.entity.*;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.domain.vo.AgentReport;
import com.workflowplatform.core.selfhealing.pipeline.agent.criteria.CriteriaLibrary;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.*;
import com.workflowplatform.core.selfhealing.pipeline.agent.prompt.AgentPromptBuilder;
import com.workflowplatform.core.selfhealing.pipeline.agent.session.AgentSessionManager;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.*;
import com.workflowplatform.core.selfhealing.pipeline.remediation.RemediationOrchestrator;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.port.ClockPort;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentRunner {

    private final AgentSessionManager sessions;
    private final AgentSessionRepository sessionRepo;
    private final AgentStepRepository stepRepo;
    private final FailureRepository failures;
    private final AgentModelPort model;
    private final AgentPromptBuilder prompts;
    private final ToolRegistry registry;
    private final ToolOutputFilter filter;
    private final CriteriaLibrary criteria;
    private final SelfHealingEnvironmentConfigService envConfig;
    private final RemediationOrchestrator remediation;
    private final SelfHealingProperties properties;
    private final ClockPort clock;

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final ExecutorService workerPool = Executors.newFixedThreadPool(8);
    private final ExecutorService readPool = Executors.newFixedThreadPool(16);
    private final String runnerId = UUID.randomUUID().toString();

    @Value("${platform.selfhealing.agent.poll-ms:5000}")
    private long pollIntervalMs;

    @Value("${platform.selfhealing.agent.max-steps:25}")
    private int maxSteps;

    @Value("${platform.selfhealing.agent.max-writes:5}")
    private int maxWrites;

    @Value("${platform.selfhealing.agent.lease-seconds:60}")
    private int leaseSeconds;

    @Value("${platform.selfhealing.agent.max-transient:3}")
    private int maxTransient;

    @PostConstruct
    void startScheduler() {
        scheduler.scheduleWithFixedDelay(
                this::safeTick, pollIntervalMs, pollIntervalMs, TimeUnit.MILLISECONDS);
        log.info("agent_runner_started runnerId={} pollIntervalMs={}", runnerId, pollIntervalMs);
    }

    @PreDestroy
    void shutdown() {
        scheduler.shutdownNow();
        workerPool.shutdownNow();
        readPool.shutdownNow();
        log.info("agent_runner_stopped runnerId={}", runnerId);
    }

    private void safeTick() {
        try {
            tick();
        } catch (Exception ex) {
            log.error("agent_tick_failed", ex);
        }
    }

    void tick() {
        var claimed = sessions.claimBatch(4, runnerId, leaseSeconds);
        for (AgentSessionEntity s : claimed) {
            workerPool.submit(() -> runSafely(s.getId()));
        }
        for (AgentSessionEntity s : sessionRepo.findExpiredLeases(
                AgentSessionStatus.RUNNING, clock.now())) {
            sessions.wake(s.getId(), "lease-expired");
        }
        for (AgentSessionEntity s : sessionRepo.findDueWaiting(
                List.of(AgentSessionStatus.WAITING_OBSERVATION), clock.now())) {
            sessions.wake(s.getId(), "observation-due");
        }
    }

    private void runSafely(UUID sessionId) {
        try {
            run(sessionId);
        } catch (Exception ex) {
            log.error("agent_run_failed sessionId={}", sessionId, ex);
            sessions.fail(sessionId, "runner-exception: " + ex.getMessage());
        }
    }

    void run(UUID sessionId) {
        AgentSessionEntity session = sessionRepo.findById(sessionId).orElse(null);
        if (session == null || session.getStatus() != AgentSessionStatus.RUNNING)
            return;

        FailureEntity failure = failures.findById(session.getFailureId()).orElse(null);
        if (failure == null || failure.getStatus().isTerminal()) {
            sessions.cancel(sessionId, "failure-closed");
            return;
        }

        var env = envConfig.getOrCreate(session.getEnvironmentId());
        Set<String> allowed = env.getAllowedActions() == null
                ? Set.of()
                : new HashSet<>(env.getAllowedActions());

        for (int turn = session.getStepCount(); turn < maxSteps; turn++) {
            if (session.getWriteCount() >= maxWrites) {
                forceFinish(session, "MAX_WRITES_REACHED");
                return;
            }

            try {
                remediation.advance(session, failure);
            } catch (Exception ex) {
                log.debug("advance_failed {}", ex.getMessage());
            }

            // Gia hạn lease trước mỗi lượt model
            sessions.renewLease(sessionId, leaseSeconds);

            session = sessionRepo.findById(sessionId).orElse(session);
            if (session.getStatus() != AgentSessionStatus.RUNNING)
                return;

            var history = stepRepo.findBySessionIdOrderBySeqAsc(sessionId);
            var messages = prompts.messages(session, failure, history);

            AgentModelPort.ModelTurn response;
            try {
                response = model.chat(new AgentModelPort.ModelRequest(
                        session.getEnvironmentId(),
                        session.getProviderSnapshotId(),
                        messages,
                        registry.specsFor(session, allowed)));
            } catch (AgentModelPort.ModelException ex) {
                if (ex.isTransient() && session.getTransientFailures() < maxTransient) {
                    sessions.retryLater(sessionId,
                            Duration.ofSeconds((long) Math.pow(2, session.getTransientFailures() + 1)),
                            "model-transient: " + ex.kind());
                    return;
                }
                sessions.fail(sessionId, "model-fatal: " + ex.getMessage());
                return;
            }

            recordModelTurn(session, response);
            session.setTokensPrompt(session.getTokensPrompt() + response.promptTokens());
            session.setTokensCompletion(session.getTokensCompletion() + response.completionTokens());
            sessionRepo.save(session);

            if (!response.hasToolCalls()) {
                session.setStrikes(session.getStrikes() + 1);
                sessionRepo.save(session);
                if (session.getStrikes() >= 2) {
                    forceFinish(session, "NO_TOOL_CALLS");
                    return;
                }
                recordSystemNote(session, "Hãy gọi tool hoặc finish. Bạn chưa gọi tool nào.");
                continue;
            }

            var outcome = processTurn(session, failure, response, allowed);
            if (outcome != null)
                return;
        }
        forceFinish(session, "MAX_STEPS_REACHED");
    }

    private enum TurnOutcome {
        YIELD, FINISH
    }

    private TurnOutcome processTurn(
            AgentSessionEntity session, FailureEntity failure,
            AgentModelPort.ModelTurn response, Set<String> allowed) {

        var readCalls = new ArrayList<AgentTool.ToolCall>();
        AgentTool.ToolCall writeCall = null;
        AgentTool.ToolCall controlCall = null;

        for (var c : response.toolCalls()) {
            var spec = registry.specOf(c.name());
            if (spec == null) {
                recordSystemNote(session, "Unknown tool: " + c.name());
                continue;
            }
            var call = new AgentTool.ToolCall(c.callId(), c.name(), c.args());
            switch (spec.kind()) {
                case READ -> readCalls.add(call);
                case WRITE -> {
                    if (writeCall != null) {
                        recordSystemNote(session, "Chỉ 1 write/lượt. Bỏ qua: " + c.name());
                    } else {
                        writeCall = call;
                    }
                }
                case CONTROL -> controlCall = call;
                default -> {
                }
            }
        }

        if (!readCalls.isEmpty()) {
            var ctx = buildToolContext(session, failure);
            var results = registry.invokeReads(readCalls, ctx, readPool);
            var env = envConfig.getOrCreate(session.getEnvironmentId());
            for (var call : readCalls) {
                var r = results.get(call.callId());
                if (r == null)
                    continue;
                var spec = registry.specOf(call.name());
                var filtered = filter.apply(r, spec, env);
                recordToolResult(session, call.name(), call.args(), filtered,
                        r.evidenceRef(), r.isOk() ? "OK" : "ERROR", null, spec.risk());
            }
        }

        if (writeCall != null) {
            var spec = registry.specOf(writeCall.name());
            var decision = remediation.submit(session, failure, writeCall.name(), writeCall.args());
            switch (decision.outcome()) {
                case DENY -> recordToolResult(session, writeCall.name(), writeCall.args(),
                        Map.of("denied", true, "reason", String.valueOf(decision.reason())),
                        null, "ERROR", decision.outcome().name(), spec.risk());
                case NEED_APPROVAL -> {
                    recordToolResult(session, writeCall.name(), writeCall.args(),
                            Map.of("status", "awaiting_approval",
                                    "runId", String.valueOf(decision.ledgerRunId())),
                            null, "OK", decision.outcome().name(), spec.risk());
                    sessions.waitApproval(session.getId(),
                            decision.ledgerRunId(), "awaiting approval: " + writeCall.name());
                    return TurnOutcome.YIELD;
                }
                case AUTO -> {
                    session.setWriteCount(session.getWriteCount() + 1);
                    sessionRepo.save(session);
                    recordToolResult(session, writeCall.name(), writeCall.args(),
                            Map.of("status", "executed",
                                    "runId", String.valueOf(decision.ledgerRunId())),
                            null, "OK", decision.outcome().name(), spec.risk());
                }
            }
        }

        if (controlCall != null) {
            var tool = registry.get(controlCall.name());
            if (tool == null) {
                recordSystemNote(session, "Control tool missing: " + controlCall.name());
                return null;
            }
            var ctx = buildToolContext(session, failure);
            var result = tool.execute(ctx, controlCall.args());
            return handleDirective(session, failure, result.directive());
        }

        return null;
    }

    private TurnOutcome handleDirective(
            AgentSessionEntity session, FailureEntity failure,
            AgentTool.Directive directive) {
        return switch (directive) {
            case AgentTool.Directive.Wait w -> {
                var resumeAt = clock.now().plusSeconds(Math.min(w.seconds(), 600));
                sessions.waitObservation(session.getId(), resumeAt, w.check());
                yield TurnOutcome.YIELD;
            }
            case AgentTool.Directive.Ask a -> {
                sessions.waitHuman(session.getId(), a.question(), a.options());
                yield TurnOutcome.YIELD;
            }
            case AgentTool.Directive.Note n -> {
                sessions.addNote(session.getId(), n.text());
                recordSystemNote(session, n.text());
                yield null;
            }
            case AgentTool.Directive.Finish f -> {
                var history = stepRepo.findBySessionIdOrderBySeqAsc(session.getId());
                var check = criteria.finishCheck(session, history, f.report());
                if (!check.ok()) {
                    session.setFinishRejections(session.getFinishRejections() + 1);
                    sessionRepo.save(session);
                    recordSystemNote(session, "Finish rejected: " + check.reason());
                    if (session.getFinishRejections() >= 2) {
                        forceFinish(session, "FINISH_REJECTED_TWICE");
                        yield TurnOutcome.FINISH;
                    }
                    yield null;
                }
                sessions.complete(session.getId(), f.report());
                yield TurnOutcome.FINISH;
            }
            case AgentTool.Directive.None ignored -> null;
        };
    }

    private void forceFinish(AgentSessionEntity session, String reason) {
        var report = new AgentReport(
                AgentOutcome.HANDED_OFF,
                "Phiên kết thúc tự động do: " + reason,
                new AgentReport.RootCause("Chưa xác định (kết thúc cưỡng bức)", List.of()),
                List.of(),
                new AgentReport.Verification(List.of(), false),
                List.of("Cần người xử lý thủ công: " + reason),
                null);
        sessions.complete(session.getId(), report);
    }

    // ── persistence helpers (delegate sang AgentSessionManager) ──

    private void recordModelTurn(AgentSessionEntity session, AgentModelPort.ModelTurn r) {
        sessions.appendStep(session.getId(), StepType.MODEL_TURN, step -> {
            step.setRole("assistant");
            step.setContent(r.text());
            step.setTokensIn(r.promptTokens());
            step.setTokensOut(r.completionTokens());
            step.setLatencyMs((int) r.latencyMs());
        });
    }

    private void recordToolResult(AgentSessionEntity session, String toolName,
            Map<String, Object> args, Map<String, Object> data, String evidenceRef,
            String status, String policyDecision, RiskTier risk) {
        sessions.appendStep(session.getId(), StepType.TOOL_RESULT, step -> {
            step.setToolName(toolName);
            step.setToolArgsJson(args);
            step.setToolResultJson(data);
            step.setEvidenceRef(evidenceRef);
            step.setStatus(status == null ? "OK" : status);
            step.setPolicyDecision(policyDecision);
            step.setRiskTier(risk == null ? null : risk.name());
        });
    }

    private void recordSystemNote(AgentSessionEntity session, String content) {
        sessions.appendStep(session.getId(), StepType.SYSTEM_NOTE, step -> {
            step.setRole("system");
            step.setContent(content);
        });
    }

    private AgentTool.ToolContext buildToolContext(AgentSessionEntity session, FailureEntity failure) {
        Set<UUID> scope = failure.getAffectedInstanceIds() == null
                ? Set.of()
                : failure.getAffectedInstanceIds().stream()
                        .filter(Objects::nonNull)
                        .collect(java.util.stream.Collectors.toSet());
        int nextSeq = (int) (stepRepo.countBySessionId(session.getId()) + 1);
        return new AgentTool.ToolContext(
                session, failure, session.getEnvironmentId(),
                new AgentTool.Scope(scope), clock.now(), nextSeq);
    }
}