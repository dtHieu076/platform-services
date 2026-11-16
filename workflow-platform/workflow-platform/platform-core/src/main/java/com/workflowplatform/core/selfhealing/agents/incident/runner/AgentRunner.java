package com.workflowplatform.core.selfhealing.agents.incident.runner;

import com.workflowplatform.core.selfhealing.agents.incident.action.RemediationOrchestrator;
import com.workflowplatform.core.selfhealing.agents.incident.prompt.AgentPromptBuilder;
import com.workflowplatform.core.selfhealing.core.action.ActionDefinition;
import com.workflowplatform.core.selfhealing.core.action.ActionRegistry;
import com.workflowplatform.core.selfhealing.core.agentruntime.AgentSessionManager;
import com.workflowplatform.core.selfhealing.core.config.SelfHealingProperties;
import com.workflowplatform.core.selfhealing.core.criteria.CriteriaLibrary;
import com.workflowplatform.core.selfhealing.core.llm.*;
import com.workflowplatform.core.selfhealing.core.tool.*;
import com.workflowplatform.core.selfhealing.domain.agent.entity.*;
import com.workflowplatform.core.selfhealing.domain.agent.enums.*;
import com.workflowplatform.core.selfhealing.domain.agent.vo.AgentReport;
import com.workflowplatform.core.selfhealing.domain.incident.entity.*;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.port.ClockPort;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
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
  private final ActionRegistry actionRegistry;
  private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
  private final ExecutorService workerPool = Executors.newFixedThreadPool(8);
  private final ExecutorService readPool = Executors.newFixedThreadPool(16);
  private final String runnerId = UUID.randomUUID().toString();
  private final Map<UUID, String> lastPrefixHash = new ConcurrentHashMap<>();
  private final Map<UUID, Integer> prevCacheMisses = new ConcurrentHashMap<>();

  @Value("${platform.selfhealing.agent.poll-ms:5000}")
  private long pollIntervalMs;

  @Value("${platform.selfhealing.agent.lease-seconds:60}")
  private int leaseSeconds;

  @Value("${platform.selfhealing.agent.max-transient:3}")
  private int maxTransient;

  @Value("${platform.selfhealing.agent.max-session-minutes:30}")
  private int maxSessionMinutes;

  @Value("${platform.selfhealing.agent.max-tokens:150000}")
  private long maxTokensBudget;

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
    log.debug("agent_tick_started runnerId={}", runnerId);

    var claimed = sessions.claimBatch(4, runnerId, leaseSeconds);

    if (!claimed.isEmpty()) {
      log.info(
          "agent_tick_sessions_claimed runnerId={} count={} sessionIds={}",
          runnerId,
          claimed.size(),
          claimed.stream().map(s -> s.getId().toString()).toList());
    }

    for (AgentSessionEntity s : claimed) {
      try {
        log.info(
            "agent_worker_submitting runnerId={} sessionId={} status={}",
            runnerId,
            s.getId(),
            s.getStatus());

        workerPool.submit(() -> runSafely(s.getId()));

      } catch (RejectedExecutionException ex) {
        log.error(
            "agent_worker_submission_rejected runnerId={} sessionId={} error={}",
            runnerId,
            s.getId(),
            ex.getMessage(),
            ex);
      }
    }

    var expiredLeases = sessionRepo.findExpiredLeases(AgentSessionStatus.RUNNING, clock.now());

    for (AgentSessionEntity s : expiredLeases) {
      log.warn(
          "agent_session_expired_lease sessionId={} status={} leaseOwner={} leaseUntil={}",
          s.getId(),
          s.getStatus(),
          s.getLeaseOwner(),
          s.getLeaseUntil());

      sessions.wake(s.getId(), "lease-expired");
    }

    var dueWaiting =
        sessionRepo.findDueWaiting(List.of(AgentSessionStatus.WAITING_OBSERVATION), clock.now());

    for (AgentSessionEntity s : dueWaiting) {
      log.info(
          "agent_session_observation_due sessionId={} status={} resumeAt={}",
          s.getId(),
          s.getStatus(),
          s.getResumeAt());

      sessions.wake(s.getId(), "observation-due");
    }

    log.debug(
        "agent_tick_completed runnerId={} claimed={} expiredLeases={} dueWaiting={}",
        runnerId,
        claimed.size(),
        expiredLeases.size(),
        dueWaiting.size());
  }

  private void runSafely(UUID sessionId) {
    log.info("agent_worker_started runnerId={} sessionId={}", runnerId, sessionId);

    try {
      run(sessionId);

      log.info("agent_worker_completed runnerId={} sessionId={}", runnerId, sessionId);

    } catch (Exception ex) {
      log.error("agent_run_failed sessionId={}", sessionId, ex);
      sessions.fail(sessionId, "runner-exception: " + ex.getMessage());
    }
  }

  void run(UUID sessionId) {
    log.info("agent_run_entered sessionId={}", sessionId);

    AgentSessionEntity session = sessionRepo.findById(sessionId).orElse(null);

    if (session == null) {
      log.warn("agent_run_skipped sessionId={} reason=SESSION_NOT_FOUND", sessionId);
      return;
    }

    log.info(
        "agent_run_session_loaded sessionId={} status={} failureId={} environmentId={}"
            + " providerSnapshotId={} stepCount={}",
        sessionId,
        session.getStatus(),
        session.getFailureId(),
        session.getEnvironmentId(),
        session.getProviderSnapshotId(),
        session.getStepCount());

    if (session.getStatus() != AgentSessionStatus.RUNNING) {
      log.warn(
          "agent_run_skipped sessionId={} reason=INVALID_STATUS actualStatus={}",
          sessionId,
          session.getStatus());
      return;
    }

    FailureEntity failure = failures.findById(session.getFailureId()).orElse(null);

    if (failure == null) {
      log.warn(
          "agent_run_skipped sessionId={} reason=FAILURE_NOT_FOUND failureId={}",
          sessionId,
          session.getFailureId());
      return;
    }

    if (failure.getStatus().isTerminal()) {
      log.warn(
          "agent_run_cancelled sessionId={} reason=FAILURE_TERMINAL failureStatus={}",
          sessionId,
          failure.getStatus());

      sessions.cancel(sessionId, "failure-closed");
      return;
    }

    log.info(
        "agent_run_failure_loaded sessionId={} failureId={} failureStatus={} failureType={}",
        sessionId,
        failure.getId(),
        failure.getStatus(),
        failure.getType());

    var env = envConfig.getOrCreate(session.getEnvironmentId());

    log.info(
        "agent_run_environment_loaded sessionId={} environmentId={} allowedActionCount={}",
        sessionId,
        session.getEnvironmentId(),
        env.getAllowedActions() == null ? 0 : env.getAllowedActions().size());

    Set<String> allowed =
        env.getAllowedActions() == null ? Set.of() : new HashSet<>(env.getAllowedActions());

    int repairs = 0;
    for (int turn = session.getStepCount(); turn < maxSteps(); turn++) {
      // F6+round: bảo vệ ngân sách (429 không tính vào maxTransient → cần chặn vòng vô hạn)
      if (overBudget(session)) {
        log.warn(
            "agent_run_stopped_before_llm sessionId={} reason=BUDGET_EXHAUSTED tokensPrompt={}"
                + " tokensCached={} tokensCompletion={} startedAt={}",
            sessionId,
            session.getTokensPrompt(),
            session.getTokensCached(),
            session.getTokensCompletion(),
            session.getStartedAt());

        forceFinish(session, "BUDGET_EXHAUSTED");
        return;
      }

      if (session.getWriteCount() >= maxWrites()) {
        log.warn(
            "agent_run_stopped_before_llm sessionId={} reason=MAX_WRITES_REACHED writeCount={}"
                + " maxWrites={}",
            sessionId,
            session.getWriteCount(),
            maxWrites());

        forceFinish(session, "MAX_WRITES_REACHED");
        return;
      }
      try {
        remediation.advance(session, failure);
      } catch (Exception ex) {
        log.debug("advance_failed {}", ex.getMessage());
      }
      sessions.renewLease(sessionId, leaseSeconds);
      session = sessionRepo.findById(sessionId).orElse(session);
      if (session.getStatus() != AgentSessionStatus.RUNNING) {
        log.warn("agent_run_interrupted sessionId={} status={}", sessionId, session.getStatus());
        return;
      }
      if (session.getStatus() != AgentSessionStatus.RUNNING) return;
      // Compaction theo lô có hysteresis
      var history = stepRepo.findBySessionIdOrderBySeqAsc(sessionId);
      int cursor = prompts.nextCompactionCursor(session, history);
      if (cursor > session.getCompactedUntilSeq()) {
        sessions.setCompactedUntil(sessionId, cursor);
        session = sessionRepo.findById(sessionId).orElse(session);
      }
      AgentPlanEntity activePlan = sessions.findActivePlan(sessionId).orElse(null);
      var messages = prompts.messages(session, failure, history, activePlan);
      var toolSpecs = registry.specsByName(frozenTools(session, allowed));
      int modelTurn =
          (int) history.stream().filter(step -> step.getType() == StepType.MODEL_TURN).count() + 1;
      log.info(
          "agent_llm_request_preparing sessionId={} turn={} providerSnapshotId={} messageCount={}"
              + " toolCount={} stepCount={}",
          sessionId,
          modelTurn,
          session.getProviderSnapshotId(),
          messages.size(),
          toolSpecs.size(),
          session.getStepCount());

      recordLlmRequest(session, modelTurn, messages, toolSpecs);

      log.info("agent_llm_request_recorded sessionId={} turn={}", sessionId, modelTurn);

      AgentModelPort.ModelTurn response;
      try {
        log.info(
            "agent_llm_call_started sessionId={} turn={} providerSnapshotId={}",
            sessionId,
            modelTurn,
            session.getProviderSnapshotId());
        response =
            model.chat(
                new AgentModelPort.ModelRequest(
                    session.getEnvironmentId(),
                    session.getProviderSnapshotId(),
                    messages,
                    toolSpecs));
        log.info(
            "agent_llm_call_succeeded sessionId={} turn={} model={} promptTokens={}"
                + " completionTokens={} cachedTokens={} latencyMs={} toolCallCount={}",
            sessionId,
            modelTurn,
            response.model(),
            response.promptTokens(),
            response.completionTokens(),
            response.cachedTokens(),
            response.latencyMs(),
            response.toolCalls().size());
      } catch (AgentModelPort.ModelException ex) {
        log.error(
            "agent_llm_call_failed sessionId={} turn={} kind={} transient={} retryAfterMs={}"
                + " message={}",
            sessionId,
            modelTurn,
            ex.kind(),
            ex.isTransient(),
            ex.retryAfterMs(),
            ex.getMessage(),
            ex);
        switch (ex.kind()) {
          case RATE_LIMIT -> {
            long wait =
                Math.max(ex.retryAfterMs(), 2_000L) + ThreadLocalRandom.current().nextLong(500);
            sessions.retryLater(sessionId, Duration.ofMillis(wait), "rate-limited", false);
            return;
          }
          case TOOL_ARGS_INVALID -> {
            if (++repairs <= 2) {
              recordSystemNote(
                  session,
                  "Your last tool call was rejected (unknown tool or invalid "
                      + "arguments). Call only listed tools and match their schemas exactly.");
              continue;
            }
          }
          case QUOTA_EXHAUSTED -> {
            String reason =
                "LLM_QUOTA_EXHAUSTED: Provider đã hết quota. "
                    + "Vui lòng kiểm tra hạn mức hoặc cấu hình thanh toán của LLM Provider. "
                    + "Chi tiết: "
                    + ex.getMessage();

            log.error(
                "agent_llm_quota_exhausted sessionId={} providerConfigId={} message={}",
                sessionId,
                session.getProviderSnapshotId(),
                ex.getMessage());

            sessions.fail(sessionId, reason);
            return;
          }
          default -> {}
        }
        if (ex.isTransient() && session.getTransientFailures() < maxTransient) {
          sessions.retryLater(
              sessionId,
              Duration.ofSeconds((long) Math.pow(2, session.getTransientFailures() + 1)),
              "model-transient: " + ex.kind(),
              true);
          return;
        }
        sessions.fail(sessionId, humanizeModelError(ex));
        return;
      }
      recordModelTurn(session, response);
      sessions.addUsage(
          sessionId, response.promptTokens(), response.completionTokens(), response.cachedTokens());
      logCall(session, turn, response, messages, toolSpecs);
      session = sessionRepo.findById(sessionId).orElse(session);
      if (!response.hasToolCalls()) {
        sessions.incrementStrikes(sessionId);
        session = sessionRepo.findById(sessionId).orElse(session);
        if (session.getStrikes() >= 2) {
          forceFinish(session, "NO_TOOL_CALLS");
          return;
        }
        recordSystemNote(session, "Call a tool or finish. You have not called any tool.");
        continue;
      }
      var outcome = processTurn(session, failure, response, allowed, activePlan);
      if (outcome != null) return;
    }
    forceFinish(session, "MAX_STEPS_REACHED");
  }

  private static String humanizeModelError(AgentModelPort.ModelException ex) {
    String hint =
        switch (ex.kind()) {
          case MODEL_NOT_FOUND ->
              "Model hoặc base URL không đúng trên provider. "
                  + "Kiểm tra lại cấu hình LLM provider (tab Config → LLM Providers).";
          case AUTH ->
              "API key không hợp lệ hoặc hết hạn. Cập nhật lại key trong LLM provider config.";
          case CONTEXT_TOO_LONG ->
              "Prompt vượt context window của model. Giảm lịch sử hoặc chọn model lớn hơn.";
          case TOOL_ARGS_INVALID ->
              "LLM trả về tool call không đúng schema. Model có thể không hỗ trợ tool calling.";
          default -> "";
        };
    return "model-fatal: "
        + ex.kind()
        + (hint.isBlank() ? "" : " — " + hint)
        + " ("
        + ex.getMessage()
        + ")";
  }

  private enum TurnOutcome {
    YIELD,
    FINISH
  }

  private TurnOutcome processTurn(
      AgentSessionEntity session,
      FailureEntity failure,
      AgentModelPort.ModelTurn response,
      Set<String> allowed,
      AgentPlanEntity activePlan) {
    var readCalls = new ArrayList<AgentTool.ToolCall>();
    AgentTool.ToolCall writeCall = null;
    AgentTool.ToolCall controlCall = null;
    for (var c : response.toolCalls()) {
      var spec = registry.specOf(c.name());
      if (spec == null) {
        // F-proto: unknown tool vẫn phải có tool result (protocol pairing)
        recordToolResult(
            session,
            c.callId(),
            c.name(),
            c.args(),
            Map.of("error", "UNKNOWN_TOOL", "valid", registry.names()),
            null,
            "ERROR",
            null,
            null);
        continue;
      }
      // F9: check quyền ở execute time, không filter khỏi danh sách (giữ schema ổn định)
      if (!registry.isPermitted(spec, session, allowed)) {
        recordToolResult(
            session,
            c.callId(),
            c.name(),
            c.args(),
            Map.of("error", "TOOL_NOT_PERMITTED"),
            null,
            "ERROR",
            "DENY",
            spec.risk());
        continue;
      }
      var call = new AgentTool.ToolCall(c.callId(), c.name(), c.args());
      switch (spec.kind()) {
        case READ -> readCalls.add(call);
        case WRITE -> {
          if (writeCall != null) {
            recordToolResult(
                session,
                c.callId(),
                c.name(),
                c.args(),
                Map.of("error", "ONE_WRITE_PER_TURN"),
                null,
                "ERROR",
                null,
                spec.risk());
          } else {
            writeCall = call;
          }
        }
        case CONTROL -> {
          // F2: 1 control/lượt — tool thứ 2 vẫn có tool result để không mồ côi call_id
          if (controlCall != null) {
            recordToolResult(
                session,
                c.callId(),
                c.name(),
                c.args(),
                Map.of("error", "ONE_CONTROL_PER_TURN"),
                null,
                "ERROR",
                null,
                spec.risk());
          } else {
            controlCall = call;
          }
        }
        default -> {}
      }
    }
    // ── reads ──
    if (!readCalls.isEmpty()) {
      var ctx = buildToolContext(session, failure);
      var results = registry.invokeReads(readCalls, ctx, readPool);
      var env = envConfig.getOrCreate(session.getEnvironmentId());
      for (var call : readCalls) {
        var r = results.get(call.callId());
        if (r == null) continue;
        var spec = registry.specOf(call.name());
        var shaped = filter.shape(r, spec, env);
        recordToolResult(
            session,
            call.callId(),
            call.name(),
            call.args(),
            shaped.view(),
            shaped.full(),
            r.evidenceRef(),
            r.isOk() ? "OK" : "ERROR",
            null,
            spec.risk());
      }
    }
    // ── write ──
    if (writeCall != null) {
      // execute_action: bóc actionType + params từ args
      String actionId = AgentTool.strArg(writeCall.args(), "actionType", null);
      Map<String, Object> params = AgentTool.mapArg(writeCall.args(), "params");
      if (actionId == null || actionId.isBlank()) {
        recordToolResult(
            session,
            writeCall.callId(),
            writeCall.name(),
            writeCall.args(),
            Map.of("error", "ACTION_TYPE_REQUIRED"),
            null,
            "ERROR",
            "DENY",
            null);
        return null; // để LLM retry với args đúng
      }
      ActionDefinition def = actionRegistry.getById(actionId).orElse(null);
      RiskTier actualRisk = def != null ? def.risk() : null;
      var decision = remediation.submit(session, failure, actionId, params);
      switch (decision.outcome()) {
        case DENY ->
            recordToolResult(
                session,
                writeCall.callId(),
                writeCall.name(),
                writeCall.args(),
                Map.of(
                    "denied",
                    true,
                    "reason",
                    String.valueOf(decision.reason()),
                    "actionType",
                    actionId),
                null,
                "ERROR",
                decision.outcome().name(),
                actualRisk);
        case NEED_APPROVAL -> {
          Map<String, Object> resultData = new LinkedHashMap<>();
          resultData.put("status", "awaiting_approval");
          resultData.put("runId", String.valueOf(decision.ledgerRunId()));
          resultData.put("actionType", actionId);
          if (actualRisk != null) resultData.put("risk", actualRisk.name());
          recordToolResult(
              session,
              writeCall.callId(),
              writeCall.name(),
              writeCall.args(),
              resultData,
              null,
              "OK",
              decision.outcome().name(),
              actualRisk);
          if (controlCall != null) {
            recordToolResult(
                session,
                controlCall.callId(),
                controlCall.name(),
                controlCall.args(),
                Map.of("status", "skipped", "reason", "write_awaiting_approval"),
                null,
                "SKIPPED",
                null,
                null);
          }
          sessions.waitApproval(
              session.getId(), decision.ledgerRunId(), "awaiting approval: " + actionId);
          return TurnOutcome.YIELD;
        }
        case AUTO -> {
          sessions.incrementWriteCount(session.getId());
          if (activePlan == null && !planHintSent(session.getId())) {
            recordSystemNote(
                session,
                "You made changes without a plan. If the fix requires multiple "
                    + "steps, call make_plan to track the remaining work.");
          }
          Map<String, Object> resultData = new LinkedHashMap<>();
          resultData.put("status", "executed");
          resultData.put("runId", String.valueOf(decision.ledgerRunId()));
          resultData.put("actionType", actionId);
          if (actualRisk != null) resultData.put("risk", actualRisk.name());
          recordToolResult(
              session,
              writeCall.callId(),
              writeCall.name(),
              writeCall.args(),
              resultData,
              null,
              "OK",
              decision.outcome().name(),
              actualRisk);
        }
      }
    }
    // ── control ──
    if (controlCall != null) {
      var tool = registry.get(controlCall.name());
      if (tool == null) {
        recordToolResult(
            session,
            controlCall.callId(),
            controlCall.name(),
            controlCall.args(),
            Map.of("error", "CONTROL_TOOL_MISSING"),
            null,
            "ERROR",
            null,
            null);
        return null;
      }
      var ctx = buildToolContext(session, failure);
      var result = tool.execute(ctx, controlCall.args());
      if (!result.isOk()) {
        recordToolResult(
            session,
            controlCall.callId(),
            controlCall.name(),
            controlCall.args(),
            Map.of("error", String.valueOf(result.error())),
            null,
            "ERROR",
            null,
            null);
        return null;
      }
      return handleDirective(session, failure, controlCall, result.directive());
    }
    return null;
  }

  private boolean planHintSent(UUID sessionId) {
    return stepRepo.findBySessionIdOrderBySeqAsc(sessionId).stream()
        .anyMatch(st ->
            st.getType() == StepType.SYSTEM_NOTE
                && st.getContent() != null
                && st.getContent().contains("made changes without a plan"));
  }

  private TurnOutcome handleDirective(
      AgentSessionEntity session,
      FailureEntity failure,
      AgentTool.ToolCall call,
      AgentTool.Directive directive) {
    return switch (directive) {
      case AgentTool.Directive.Wait w -> {
        int sec = Math.min(w.seconds(), 600);
        var resumeAt = clock.now().plusSeconds(sec);
        ack(session, call, Map.of("status", "waiting", "seconds", sec));
        sessions.waitObservation(session.getId(), resumeAt, w.check());
        yield TurnOutcome.YIELD;
      }
      case AgentTool.Directive.Ask a -> {
        ack(session, call, Map.of("status", "asked"));
        sessions.waitHuman(session.getId(), a.question(), a.options());
        yield TurnOutcome.YIELD;
      }
      case AgentTool.Directive.Note n -> {
        sessions.addNote(session.getId(), n.text()); // Case file, không nhân đôi SYSTEM_NOTE
        ack(session, call, Map.of("status", "noted"));
        yield null;
      }
      case AgentTool.Directive.Finish f -> {
        var history = stepRepo.findBySessionIdOrderBySeqAsc(session.getId());
        var check = criteria.finishCheck(session, history, f.report());
        if (!check.ok()) {
          ack(
              session,
              call,
              Map.of("status", "rejected", "reason", String.valueOf(check.reason())));
          sessions.incrementFinishRejections(session.getId());
          session = sessionRepo.findById(session.getId()).orElse(session);
          if (session.getFinishRejections() >= 2) {
            forceFinish(session, "FINISH_REJECTED_TWICE");
            yield TurnOutcome.FINISH;
          }
          yield null;
        }
        ack(session, call, Map.of("status", "accepted"));
        sessions.complete(session.getId(), f.report());
        yield TurnOutcome.FINISH;
      }
      case AgentTool.Directive.Plan p -> {
        List<AgentPlanEntity.PlanStep> steps = new ArrayList<>();
        for (int i = 0; i < p.steps().size(); i++) {
          var spec = p.steps().get(i);
          steps.add(
              new AgentPlanEntity.PlanStep(
                  i,
                  spec.description(),
                  spec.expectedTool(),
                  spec.expectedParams(),
                  AgentPlanEntity.STEP_PENDING,
                  null,
                  List.of(),
                  null,
                  null));
        }
        try {
          AgentPlanEntity plan = sessions.savePlan(session.getId(), p.rationale(), steps);
          ack(
              session,
              call,
              Map.of(
                  "status", "plan_created",
                  "planId", plan.getId().toString(),
                  "version", plan.getVersion(),
                  "stepCount", steps.size()));
        } catch (IllegalStateException ex) {
          ack(session, call, Map.of("error", ex.getMessage()));
        }
        yield null;
      }
      case AgentTool.Directive.PlanStepUpdate u -> {
        try {
          AgentPlanEntity plan =
              sessions.updatePlanStep(
                  session.getId(), u.stepIndex(), u.status(), u.outcome(), u.evidenceRefs());
          ack(
              session,
              call,
              Map.of(
                  "status", "step_updated",
                  "stepIndex", u.stepIndex(),
                  "stepStatus", u.status(),
                  "planStatus", plan.getStatus()));
        } catch (IllegalStateException | IllegalArgumentException ex) {
          ack(session, call, Map.of("error", ex.getMessage()));
        }
        yield null;
      }
      case AgentTool.Directive.AbandonPlan a -> {
        try {
          sessions.abandonPlan(session.getId(), a.reason());
          ack(session, call, Map.of("status", "plan_abandoned"));
        } catch (IllegalStateException ex) {
          ack(session, call, Map.of("error", ex.getMessage()));
        }
        yield null;
      }
      case AgentTool.Directive.None ignored -> {
        ack(session, call, Map.of("status", "ok"));
        yield null;
      }
    };
  }

  private void forceFinish(AgentSessionEntity session, String reason) {
    var report =
        new AgentReport(
            AgentOutcome.HANDED_OFF,
            "Phiên kết thúc tự động do: " + reason,
            new AgentReport.RootCause("Chưa xác định (kết thúc cưỡng bức)", List.of()),
            List.of(),
            new AgentReport.Verification(List.of(), false),
            List.of("Cần người xử lý thủ công: " + reason),
            null);
    sessions.complete(session.getId(), report);
  }

  private void recordLlmRequest(
      AgentSessionEntity session,
      int turn,
      List<AgentModelPort.Message> messages,
      List<AgentTool.ToolSpec> toolSpecs) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("turn", turn);
    payload.put("environmentId", session.getEnvironmentId());
    payload.put("providerConfigId", session.getProviderSnapshotId());
    List<Map<String, Object>> messagePayload =
        messages.stream()
            .map(message -> {
              Map<String, Object> item = new LinkedHashMap<>();
              item.put("role", message.role());
              item.put("content", message.content());
              item.put("toolCallId", message.toolCallId());
              item.put("toolName", message.toolName());
              item.put(
                  "toolCalls",
                  message.toolCalls().stream()
                      .map(call -> {
                        Map<String, Object> toolCall = new LinkedHashMap<>();
                        toolCall.put("callId", call.callId());
                        toolCall.put("name", call.name());
                        toolCall.put("args", call.args());
                        return toolCall;
                      })
                      .toList());
              return item;
            })
            .toList();
    List<Map<String, Object>> toolPayload =
        toolSpecs.stream()
            .map(spec -> {
              Map<String, Object> item = new LinkedHashMap<>();
              item.put("name", spec.name());
              item.put("description", spec.description());
              item.put("kind", spec.kind());
              item.put("risk", spec.risk());
              item.put("inputSchema", spec.inputSchema());
              item.put("systemBoundParams", spec.systemBoundParams());
              item.put("supportsBatch", spec.supportsBatch());
              item.put("timeoutSeconds", spec.timeoutSeconds());
              item.put("maxResultChars", spec.maxResultChars());
              return item;
            })
            .toList();
    payload.put("messages", messagePayload);
    payload.put("tools", toolPayload);
    String content = CanonicalJson.write(payload);
    sessions.appendStep(
        session.getId(),
        StepType.LLM_REQUEST,
        step -> {
          step.setRole("agent");
          step.setContent(content);
          step.setStatus("OK");
        });
  }

  // ── persistence helpers ──
  private void recordModelTurn(AgentSessionEntity session, AgentModelPort.ModelTurn r) {
    sessions.appendStep(
        session.getId(),
        StepType.MODEL_TURN,
        step -> {
          step.setRole("assistant");
          step.setContent(r.text());
          step.setToolCallsJson(
              r.toolCalls().stream()
                  .<Map<String, Object>>map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", c.callId());
                    m.put("name", c.name());
                    m.put("args", c.args());
                    return m;
                  })
                  .toList());
          step.setTokensIn(r.promptTokens());
          step.setTokensOut(r.completionTokens());
          step.setTokensCached(r.cachedTokens());
          step.setLatencyMs((int) r.latencyMs());
        });
  }

  private void recordToolResult(
      AgentSessionEntity session,
      String callId,
      String toolName,
      Map<String, Object> args,
      Map<String, Object> data,
      String evidenceRef,
      String status,
      String policyDecision,
      RiskTier risk) {
    recordToolResult(
        session, callId, toolName, args, data, null, evidenceRef, status, policyDecision, risk);
  }

  private void recordToolResult(
      AgentSessionEntity session,
      String callId,
      String toolName,
      Map<String, Object> args,
      Map<String, Object> data,
      Map<String, Object> full,
      String evidenceRef,
      String status,
      String policyDecision,
      RiskTier risk) {
    sessions.appendStep(
        session.getId(),
        StepType.TOOL_RESULT,
        step -> {
          step.setToolCallId(callId);
          step.setToolName(toolName);
          step.setToolArgsJson(args);
          step.setToolResultJson(data);
          step.setToolResultFullJson(full);
          step.setEvidenceRef(evidenceRef != null ? evidenceRef : "E" + step.getSeq());
          step.setStatus(status == null ? "OK" : status);
          step.setPolicyDecision(policyDecision);
          step.setRiskTier(risk == null ? null : risk.name());
        });
  }

  private void recordSystemNote(AgentSessionEntity session, String content) {
    sessions.appendStep(
        session.getId(),
        StepType.SYSTEM_NOTE,
        step -> {
          step.setRole("system");
          step.setContent(content);
        });
  }

  private void ack(AgentSessionEntity session, AgentTool.ToolCall call, Map<String, Object> data) {
    recordToolResult(
        session, call.callId(), call.name(), call.args(), data, null, "OK", null, null);
  }

  private AgentTool.ToolContext buildToolContext(
      AgentSessionEntity session, FailureEntity failure) {
    Set<UUID> scope =
        failure.getAffectedInstanceIds() == null
            ? Set.of()
            : failure.getAffectedInstanceIds().stream()
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
    int nextSeq = (int) (stepRepo.countBySessionId(session.getId()) + 1);
    return new AgentTool.ToolContext(
        session,
        failure,
        session.getEnvironmentId(),
        new AgentTool.Scope(scope),
        clock.now(),
        nextSeq);
  }

  private List<String> frozenTools(AgentSessionEntity s, Set<String> allowed) {
    var f = s.getFrozenToolsJson();
    if (f != null && !f.isEmpty()) return f;
    return sessions.freezeTools(
        s.getId(), registry.specsFor(s, allowed).stream().map(AgentTool.ToolSpec::name).toList());
  }

  private boolean overBudget(AgentSessionEntity s) {
    boolean time =
        s.getStartedAt() != null
            && Duration.between(s.getStartedAt(), clock.now()).toMinutes() >= maxSessionMinutes;
    boolean tokens =
        s.getTokensPrompt() - s.getTokensCached() + s.getTokensCompletion() >= maxTokensBudget;
    return time || tokens;
  }

  private void logCall(
      AgentSessionEntity s,
      int turn,
      AgentModelPort.ModelTurn r,
      List<AgentModelPort.Message> msgs,
      List<AgentTool.ToolSpec> specs) {
    String tools =
        specs.stream()
            .map(t -> t.name() + t.description() + CanonicalJson.write(t.inputSchema()))
            .collect(java.util.stream.Collectors.joining());
    // F4: guard nếu messages < 2, null-safe content
    String prefix =
        tools
            + (msgs.size() > 0 && msgs.get(0).content() != null ? msgs.get(0).content() : "")
            + (msgs.size() > 1 && msgs.get(1).content() != null ? msgs.get(1).content() : "");
    // F5: SHA-256 thay hashCode (32-bit có collision thật → false-negative cache OK)
    String hash = sha256Hex(prefix).substring(0, 16);
    String prev = lastPrefixHash.put(s.getId(), hash);
    if (lastPrefixHash.size() > 1000) lastPrefixHash.clear();
    int pt = Math.max(1, r.promptTokens());
    log.info(
        "llm_call session={} turn={} model={} prompt={} cached={} ({}%) completion={} "
            + "toolsEst={} prefixHash={} latencyMs={}",
        s.getId(),
        turn,
        r.model(),
        r.promptTokens(),
        r.cachedTokens(),
        100 * r.cachedTokens() / pt,
        r.completionTokens(),
        (tools.length() + 3) / 4,
        hash,
        r.latencyMs());
    if (prev != null && !prev.equals(hash))
      log.warn("prefix_changed session={} {}->{} (cache bị vô hiệu)", s.getId(), prev, hash);
    // Cache miss chỉ đáng warn nếu 3 turn liên tiếp đều miss — Groq có thể
    // evict/refresh cache giữa các turn (ví dụ sau 429 window reset).
    // 1-2 turn lẻ cached=0 là bình thường.
    if (turn >= 2
        && r.cachedTokens() == 0
        && String.valueOf(r.model()).contains("gpt-oss")
        && prevCacheMisses.getOrDefault(s.getId(), 0) >= 2) {
      log.warn(
          "prefix_cache_miss_persistent session={} turn={} "
              + "(3 turns liên tiếp cached=0 — kiểm tra model/tier)",
          s.getId(),
          turn);
    }
    // Track miss streak
    if (r.cachedTokens() == 0 && turn >= 1) {
      prevCacheMisses.merge(s.getId(), 1, Integer::sum);
    } else {
      prevCacheMisses.remove(s.getId());
    }
    if (prevCacheMisses.size() > 1000) prevCacheMisses.clear();
  }

  private static String sha256Hex(String s) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      return Integer.toHexString(s.hashCode());
    }
  }

  // F6: maxSteps/maxWrites đọc từ SelfHealingProperties → cùng nguồn với
  // AgentPromptBuilder.budget()
  private int maxSteps() {
    var a = properties.agent();
    return a != null && a.maxSteps() != null ? a.maxSteps() : 25;
  }

  private int maxWrites() {
    var a = properties.agent();
    return a != null && a.maxWrites() != null ? a.maxWrites() : 5;
  }
}
