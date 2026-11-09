package com.workflowplatform.core.selfhealing.pipeline.remediation;

import com.workflowplatform.core.platform.security.crypto.HmacSigner;
import com.workflowplatform.core.selfhealing.domain.entity.*;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.domain.vo.PolicyDecision;
import com.workflowplatform.core.selfhealing.integration.notification.NotificationPort;
import com.workflowplatform.core.selfhealing.pipeline.agent.session.AgentSessionManager;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.ToolRegistry;
import com.workflowplatform.core.selfhealing.pipeline.remediation.policy.PolicyGate;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.selfhealing.service.ApprovalTokenService;
import com.workflowplatform.core.selfhealing.service.FailureLifecycleService;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class RemediationOrchestrator {

    private final FailureRepository failures;
    private final RemediationRunRepository runs;
    private final PolicyGate gate;
    private final ToolRegistry tools;
    private final ApprovalTokenService approvalTokens;
    private final NotificationPort notifications;
    private final FailureLifecycleService lifecycle;
    private final SelfHealingEnvironmentConfigService envConfig;
    private final AgentSessionManager sessions;
    private final HmacSigner hmacSigner;
    private final ClockPort clock;

    @Value("${platform.selfhealing.approval.public-base-url:http://localhost:8080}")
    private String publicBaseUrl;
    @Value("${platform.selfhealing.approval.hmac-secret:changeme-approval-secret}")
    private String approvalSecret;

    public record WriteDecision(PolicyOutcome outcome, UUID ledgerRunId, String reason) {
    }

    // ── submit: agent yêu cầu write ──

    @Transactional
    public WriteDecision submit(AgentSessionEntity session, FailureEntity failure,
            String toolName, Map<String, Object> args) {
        AgentTool.ToolSpec spec = tools.specOf(toolName);
        if (spec == null || spec.kind() != ToolKind.WRITE || spec.actionType() == null) {
            return new WriteDecision(PolicyOutcome.DENY, null, "NOT_A_WRITE_TOOL");
        }

        // idempotency: 1 write / step
        String key = session.getId() + ":" + session.getStepCount();
        Optional<RemediationRunEntity> existing = runs.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return new WriteDecision(
                    PolicyOutcome.valueOf(existing.get().getPolicyDecision()),
                    existing.get().getId(),
                    "idempotent_replay");
        }

        Set<UUID> scope = extractScope(args, failure);
        var env = envConfig.getOrCreate(session.getEnvironmentId());
        int retries = countRetries(failure);
        PolicyDecision decision = gate.evaluate(new PolicyGate.PolicyInput(
                session, failure, env, spec, scope, session.getWriteCount(), retries));

        RemediationRunEntity run = RemediationRunEntity.create(
                failure.getId(), spec.actionType(), args,
                decision.outcome().name(), decision.reason(), key, clock.now());
        run.setSessionId(session.getId());
        run.setScopeJson(Map.of("instanceIds",
                scope.stream().map(UUID::toString).toList()));

        switch (decision.outcome()) {
            case DENY -> {
                run.setStatus(RemediationStatus.FAILED);
                runs.save(run);
                return new WriteDecision(PolicyOutcome.DENY, run.getId(), decision.reason());
            }
            case NEED_APPROVAL -> {
                run.awaitApproval(clock.now());
                runs.save(run);
                requestApproval(failure, run, session, clock.now(), spec);
                return new WriteDecision(PolicyOutcome.NEED_APPROVAL, run.getId(), decision.reason());
            }
            case AUTO -> {
                run.approve(null, clock.now());
                runs.save(run);
                executeRun(failure, run, null);
                return new WriteDecision(PolicyOutcome.AUTO, run.getId(), decision.reason());
            }
            default -> {
                return new WriteDecision(PolicyOutcome.DENY, run.getId(), "unknown");
            }
        }
    }

    /** Không còn trạng thái PENDING treo — method giữ cho API tương thích. */
    @Transactional
    public void advance(AgentSessionEntity session, FailureEntity failure) {
        List<RemediationRunEntity> active = runs.findBySessionIdOrderByCreatedAtDesc(session.getId());
        for (RemediationRunEntity run : active) {
            if (run.getStatus() == RemediationStatus.PENDING) {
                try {
                    executeRun(failure, run, null);
                } catch (Exception ex) {
                    log.warn("advance_execute_failed {}", ex.getMessage());
                }
            }
        }
    }

    // ── approve/reject — đánh thức session sau khi có quyết định ──

    @Transactional
    public RemediationRunEntity approveAndExecute(UUID runId, UUID approverId) {
        RemediationRunEntity run = runs.findById(runId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Run not found"));
        if (run.getStatus() != RemediationStatus.AWAITING_APPROVAL
                && run.getStatus() != RemediationStatus.PENDING) {
            throw BusinessException.of(ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "Run cannot be approved in status " + run.getStatus());
        }
        FailureEntity failure = failures.findById(run.getFailureId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found"));
        run.approve(approverId, clock.now());
        runs.save(run);
        executeRun(failure, run, approverId);
        noteApprovalResult(run, approverId, "APPROVED", null);
        wakeIfSession(run, "approved-by:" + approverId);
        return run;
    }

    @Transactional
    public RemediationRunEntity rejectRun(UUID runId, UUID approverId, String reason) {
        RemediationRunEntity run = runs.findById(runId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Run not found"));
        if (run.getStatus() != RemediationStatus.AWAITING_APPROVAL) {
            throw BusinessException.of(ErrorCode.SELF_HEALING_INVALID_TRANSITION,
                    "Run is not awaiting approval");
        }
        run.escalate(clock.now());
        runs.save(run);
        noteApprovalResult(run, approverId, "REJECTED", reason);
        wakeIfSession(run, "approval-rejected: " + (reason == null ? "" : reason));
        return run;
    }

    /**
    * Ghi SYSTEM_NOTE vào session để LLM biết kết quả approval khi resume.
    *
    * <p>Không có bước này, LLM sẽ thấy step cũ 'awaiting_approval' trong history
    * và có thể retry lại cùng tool thay vì check success criteria → loop vô ích.
    */
    private void noteApprovalResult(RemediationRunEntity run, UUID approverId,
            String decision, String reason) {
        if (run.getSessionId() == null) {
            return;
        }
        StringBuilder sb = new StringBuilder("[APPROVAL_RESULT] ");
        sb.append("decision=").append(decision);
        sb.append(" runId=").append(run.getId());
        sb.append(" actionType=").append(run.getActionType());
        sb.append(" finalStatus=").append(run.getStatus());
        if (approverId != null) {
            sb.append(" approverId=").append(approverId);
        }
        if (reason != null && !reason.isBlank()) {
            sb.append(" reason=\"").append(reason.replace('\n', ' ').trim()).append('"');
        }
        Map<String, Object> result = run.getExecutionResult();
        if (result != null && !result.isEmpty()) {
            Object msg = result.get("message");
            if (msg != null) {
                sb.append(" message=\"").append(String.valueOf(msg).replace('\n', ' ')).append('"');
            }
        }
        try {
            sessions.appendStep(run.getSessionId(), StepType.SYSTEM_NOTE, step -> {
                step.setRole("system");
                step.setContent(sb.toString());
            });
        } catch (RuntimeException ex) {
            log.warn("note_approval_result_failed runId={} error={}", run.getId(), ex.getMessage());
        }
    }

    @Transactional
    public RemediationRunEntity executeManual(RemediationRunEntity run) {
        FailureEntity failure = failures.findById(run.getFailureId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found"));
        executeRun(failure, run, null);
        return run;
    }

    // ── internal ──

    private void wakeIfSession(RemediationRunEntity run, String reason) {
        if (run.getSessionId() != null) {
            sessions.wake(run.getSessionId(), reason);
        }
    }

    private void executeRun(FailureEntity failure, RemediationRunEntity run, UUID actorId) {
        Instant now = clock.now();
        AgentTool tool = tools.findByActionType(run.getActionType()).orElse(null);
        if (tool == null) {
            run.markExecuting(now);
            run.markFailed(Map.of("error", "NO_EXECUTOR:" + run.getActionType()), now);
            runs.save(run);
            lifecycle.escalate(failure.getId(), "No executor for " + run.getActionType(), actorId);
            return;
        }
        try {
            run.markExecuting(now);
            runs.save(run);
            lifecycle.transition(failure.getId(), FailureStatus.REMEDIATING,
                    "execute:" + tool.spec().name(), actorId);

            var ctx = new AgentTool.ToolContext(
                    null, failure, failure.getEnvironmentId(),
                    new AgentTool.Scope(new HashSet<>(
                            failure.getAffectedInstanceIds() == null
                                    ? List.of()
                                    : failure.getAffectedInstanceIds())),
                    now, 0);
            AgentTool.ToolResult result = tools.safeExecute(tool, ctx, run.getParams());
            if (result.isOk()) {
                run.markSucceeded(result.data(), clock.now());
            } else {
                run.markFailed(Map.of("error", result.error()), clock.now());
            }
            runs.save(run);
            notifyRemediation(failure.getEnvironmentId(), run, result.isOk(), result.error());
        } catch (RuntimeException ex) {
            try {
                run.markFailed(Map.of("error", String.valueOf(ex.getMessage())), clock.now());
                runs.save(run);
            } catch (RuntimeException ignored) {
            }
            lifecycle.escalate(failure.getId(),
                    "Execution error: " + ex.getMessage(), actorId);
        }
    }

    private void requestApproval(FailureEntity failure, RemediationRunEntity run,
            AgentSessionEntity session, Instant now, AgentTool.ToolSpec spec) {
        var issued = approvalTokens.issue(run.getId(), failure.getId(), now);
        String signedPayload = failure.getId() + "|" + run.getId() + "|" + issued.expiresAt().toEpochMilli();
        String sig = hmacSigner.sign(signedPayload, approvalSecret);
        String base = publicBaseUrl == null ? "" : publicBaseUrl.replaceAll("/+$", "");
        String approveUrl = base + "/api/v1/selfhealing/approvals/callback"
                + "?token=" + issued.rawToken()
                + "&f=" + failure.getId()
                + "&r=" + run.getId()
                + "&exp=" + issued.expiresAt().toEpochMilli()
                + "&sig=" + sig;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("failureId", failure.getId().toString());
        payload.put("remediationRunId", run.getId().toString());
        payload.put("sessionId", session == null ? null : session.getId().toString());
        payload.put("toolName", spec.name());
        payload.put("riskTier", spec.risk().name());
        payload.put("params", run.getParams());
        payload.put("approveUrl", approveUrl);
        payload.put("expiresAt", issued.expiresAt().toString());
        notifications.dispatch(failure.getEnvironmentId(), "agent.approval.requested", payload);
        lifecycle.transition(failure.getId(), FailureStatus.AWAITING_APPROVAL,
                "approval-requested", null);
    }

    private void notifyRemediation(UUID envId, RemediationRunEntity run,
            boolean success, String message) {
        if (envId == null)
            return;
        try {
            notifications.dispatch(envId,
                    success ? "agent.remediation.succeeded" : "agent.remediation.failed",
                    Map.of(
                            "runId", run.getId().toString(),
                            "failureId", run.getFailureId().toString(),
                            "actionType", run.getActionType().name(),
                            "message", message == null ? "" : message));
        } catch (RuntimeException ex) {
            log.debug("notify_remediation_failed {}", ex.getMessage());
        }
    }

    private int countRetries(FailureEntity failure) {
        return (int) runs.findByFailureIdOrderByCreatedAtDesc(failure.getId()).stream()
                .filter(r -> r.getActionType() == RemediationActionType.RETRY)
                .filter(r -> r.getStatus() == RemediationStatus.SUCCEEDED
                        || r.getStatus() == RemediationStatus.VERIFIED)
                .count();
    }

    private static Set<UUID> extractScope(Map<String, Object> args, FailureEntity failure) {
        Object raw = args == null ? null : args.get("instanceId");
        if (raw != null) {
            try {
                return Set.of(UUID.fromString(String.valueOf(raw)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return failure.getAffectedInstanceIds() == null ? Set.of()
                : new HashSet<>(failure.getAffectedInstanceIds());
    }
}