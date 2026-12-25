package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.selfhealing.agents.incident.prompt.AgentPromptBuilder;
import com.workflowplatform.core.selfhealing.api.dto.AgentContracts;
import com.workflowplatform.core.selfhealing.api.dto.AgentContracts.AgentSessionResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts;
import com.workflowplatform.core.selfhealing.core.agentruntime.AgentSessionManager;
import com.workflowplatform.core.selfhealing.core.llm.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.domain.agent.entity.*;
import com.workflowplatform.core.selfhealing.domain.agent.enums.*;
import com.workflowplatform.core.selfhealing.domain.incident.entity.*;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.selfhealing.service.AgentSessionService;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AgentSessionServiceImpl implements AgentSessionService {

  private final AgentSessionRepository sessions;
  private final AgentStepRepository steps;
  private final FailureRepository failures;
  private final AgentSessionManager mgr;
  private final AgentPromptBuilder prompts;
  private final LlmProviderResolver resolver;
  private final SelfHealingEnvironmentConfigService envConfig;
  private final ClockPort clock;
  private final AgentPlanRepository plans;
  private final RemediationRunRepository remediationRuns;

  @Override
  @Transactional(readOnly = true)
  public List<AgentSessionResponse> list(UUID envId, UUID failureId) {
    return sessions.findByFailureIdOrderByCreatedAtDesc(failureId).stream()
        .filter(s -> envId.equals(s.getEnvironmentId()))
        .map(s -> toResponse(s, List.of()))
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<AgentSessionResponse> listPending(UUID envId) {
    return sessions
        .findByEnvironmentIdAndStatusInOrderByCreatedAtDesc(
            envId, List.of(AgentSessionStatus.WAITING_APPROVAL, AgentSessionStatus.WAITING_HUMAN))
        .stream()
        .map(s -> toResponse(s, steps.findBySessionIdOrderBySeqAsc(s.getId())))
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public AgentSessionResponse detail(UUID envId, UUID sessionId) {
    var s = loadOrThrow(envId, sessionId);
    var stepList = steps.findBySessionIdOrderBySeqAsc(sessionId);
    return toResponse(s, stepList);
  }

  @Override
  @Transactional
  public AgentSessionResponse resume(UUID envId, UUID sessionId, UUID actorId) {

    // Validate session ownership and environment.
    loadOrThrow(envId, sessionId);

    AgentSessionEntity resumed = mgr.resumeAfterMaxSteps(sessionId, actorId);

    return toResponse(resumed, steps.findBySessionIdOrderBySeqAsc(sessionId));
  }

  @Override
  @Transactional
  public AgentSessionResponse investigate(UUID envId, UUID failureId, UUID actorId) {
    FailureEntity failure =
        failures
            .findById(failureId)
            .filter(f -> envId.equals(f.getEnvironmentId()))
            .orElseThrow(() ->
                BusinessException.of(
                    ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found"));

    // Validate failure còn active
    if (failure.getStatus().isTerminal()) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION,
          "SELF_HEALING_CANNOT_INVESTIGATE_TERMINAL_" + failure.getStatus());
    }

    var provider =
        resolver
            .findActive(envId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "No active LLM provider"));
    var cfg = envConfig.getOrCreate(envId);
    AutonomyLevel autonomy = parseAutonomy(cfg.getAutonomyLevel());

    // Trigger phân biệt manual vs auto; actorId null = auto
    String trigger = actorId == null ? "AUTO" : "MANUAL";

    var session =
        mgr.create(
            failure,
            "AGENT",
            trigger,
            autonomy,
            provider.getId(),
            provider.getProvider(),
            provider.getModel(),
            prompts.buildBriefing(failure));

    if (actorId != null) {
      session = mgr.resumeQueuedSessionImmediately(session.getId(), actorId);
    }

    return toResponse(session, steps.findBySessionIdOrderBySeqAsc(session.getId()));
  }

  @Override
  @Transactional
  public void cancel(UUID envId, UUID sessionId, String reason) {
    loadOrThrow(envId, sessionId);
    mgr.cancel(sessionId, reason == null ? "user cancelled" : reason);
  }

  @Override
  @Transactional
  public AgentSessionResponse answer(UUID envId, UUID sessionId, String answer, UUID actorId) {
    var s = loadOrThrow(envId, sessionId);
    if (s.getStatus() != AgentSessionStatus.WAITING_HUMAN) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Session is not waiting for human");
    }
    if (answer == null || answer.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_AGENT_ANSWER_REQUIRED");
    }

    // Lưu câu trả lời qua single-writer (seq do AgentSessionManager cấp)
    mgr.appendStep(
        sessionId,
        StepType.HUMAN_ANSWER,
        step -> {
          step.setRole("user");
          step.setContent(answer);
          step.setStatus("OK");
        });

    // Wake — reason ghi kèm actor để audit
    mgr.wake(sessionId, "human-answer-by:" + (actorId == null ? "SYSTEM" : actorId.toString()));

    return detail(envId, sessionId);
  }

  // ── helpers ──

  private AgentSessionEntity loadOrThrow(UUID envId, UUID sessionId) {
    return sessions
        .findById(sessionId)
        .filter(s -> envId.equals(s.getEnvironmentId()))
        .orElseThrow(() ->
            BusinessException.of(ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Session not found"));
  }

  private static AutonomyLevel parseAutonomy(int level) {
    return switch (Math.max(0, Math.min(2, level))) {
      case 0 -> AutonomyLevel.L0;
      case 1 -> AutonomyLevel.L1;
      default -> AutonomyLevel.L2;
    };
  }

  @Override
  @Transactional(readOnly = true)
  public AgentContracts.AgentRoiOverviewResponse getRoi(UUID envId, Instant from, Instant to) {
    Objects.requireNonNull(envId, "envId");
    Instant effectiveTo = to == null ? clock.now() : to;
    Instant effectiveFrom = from == null ? effectiveTo.minusSeconds(30L * 24 * 3600) : from;

    List<AgentSessionEntity> all =
        sessions.findByEnvironmentIdAndCreatedAtBetween(envId, effectiveFrom, effectiveTo);

    long total = all.size();
    long success = 0, partial = 0, failed = 0;
    long totalSavedMinutes = 0L;
    long totalHumanTouches = 0L;
    Map<String, long[]> weekly = new TreeMap<>();

    for (AgentSessionEntity s : all) {
      if (s.getOutcome() == null) {
        failed++;
        continue;
      }
      switch (s.getOutcome()) {
        case RESOLVED_VERIFIED, NO_ACTION_NEEDED -> success++;
        case MITIGATED_UNVERIFIED -> partial++;
        case HANDED_OFF -> failed++;
      }

      if (s.getOutcome().isSuccess()
          && s.getStartedAt() != null
          && s.getEndedAt() != null
          && s.getEstimatedManualMinutes() != null) {
        long actualMinutes =
            Math.max(0L, java.time.Duration.between(s.getStartedAt(), s.getEndedAt()).toMinutes());
        long saved = Math.max(0L, s.getEstimatedManualMinutes() - actualMinutes);
        totalSavedMinutes += saved;

        String weekKey = weekKeyOf(s.getCreatedAt());
        weekly.computeIfAbsent(weekKey, k -> new long[2]);
        weekly.get(weekKey)[0] += saved;
        weekly.get(weekKey)[1] += 1;
      }

      totalHumanTouches += s.getHumanTouchesCount();
    }

    double avgHuman = total == 0 ? 0.0 : (double) totalHumanTouches / total;

    List<AgentContracts.RoiTrendPoint> trend =
        weekly.entrySet().stream()
            .map(e ->
                new AgentContracts.RoiTrendPoint(
                    e.getKey(), e.getValue()[0], (int) e.getValue()[1]))
            .toList();

    return new AgentContracts.AgentRoiOverviewResponse(
        effectiveFrom.toString(),
        effectiveTo.toString(),
        total,
        success,
        partial,
        failed,
        totalSavedMinutes,
        avgHuman,
        trend);
  }

  private static String weekKeyOf(Instant t) {
    java.time.LocalDate date = t.atZone(java.time.ZoneOffset.UTC).toLocalDate();
    java.time.LocalDate monday = date.minusDays(date.getDayOfWeek().getValue() - 1L);
    return monday.toString();
  }

  @Override
  @Transactional(readOnly = true)
  public AgentContracts.AgentReportResponse getReport(UUID envId, UUID sessionId) {
    AgentSessionEntity s = loadOrThrow(envId, sessionId);
    if (s.getReportMarkdown() == null) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Report chưa sinh — session có thể chưa complete");
    }
    return new AgentContracts.AgentReportResponse(s.getId(), s.getReportMarkdown(), s.getEndedAt());
  }

  @Override
  @Transactional(readOnly = true)
  public List<ConfigContracts.AuditExportRow> auditExport(UUID envId, Instant from, Instant to) {
    Instant effectiveTo = to == null ? clock.now() : to;
    Instant effectiveFrom = from == null ? effectiveTo.minusSeconds(30L * 24 * 3600) : from;

    List<AgentSessionEntity> allSessions = sessions.findAll();
    List<ConfigContracts.AuditExportRow> results = new ArrayList<>();

    for (AgentSessionEntity s : allSessions) {
      if (!envId.equals(s.getEnvironmentId())) continue;
      if (s.getCreatedAt() == null
          || s.getCreatedAt().isBefore(effectiveFrom)
          || s.getCreatedAt().isAfter(effectiveTo)) continue;

      List<RemediationRunEntity> runs =
          remediationRuns.findBySessionIdOrderByCreatedAtDesc(s.getId());
      if (runs.isEmpty()) {
        results.add(
            new ConfigContracts.AuditExportRow(
                s.getId(),
                s.getFailureId(),
                "NONE",
                "NONE",
                null,
                null,
                s.getStatus().name(),
                s.getOutcome() == null ? null : s.getOutcome().name(),
                s.getCreatedAt()));
        continue;
      }

      for (RemediationRunEntity run : runs) {
        results.add(
            new ConfigContracts.AuditExportRow(
                s.getId(),
                s.getFailureId(),
                run.getActionType() == null ? null : run.getActionType().name(),
                run.getPolicyDecision(),
                run.getApprovedBy(),
                run.getApprovedAt(),
                run.getStatus() == null ? null : run.getStatus().name(),
                s.getOutcome() == null ? null : s.getOutcome().name(),
                run.getCreatedAt()));
      }
    }

    results.sort(
        Comparator.comparing(
            ConfigContracts.AuditExportRow::occurredAt,
            Comparator.nullsLast(Comparator.reverseOrder())));
    return results;
  }

  private AgentSessionResponse toResponse(AgentSessionEntity s, List<AgentStepEntity> stepsList) {
    AgentPlanEntity plan = plans.findFirstBySessionIdOrderByVersionDesc(s.getId()).orElse(null);
    return new AgentSessionResponse(
        s.getId(),
        s.getFailureId(),
        s.getStatus().name(),
        s.getMode(),
        s.getOutcome() == null ? null : s.getOutcome().name(),
        s.getStepCount(),
        s.getWriteCount(),
        s.getTokensPrompt(),
        s.getTokensCompletion(),
        s.getEstimatedManualMinutes(),
        s.getHumanTouchesCount(),
        s.getAutoActionsCount(),
        s.getReportMarkdown(),
        s.getBriefingJson(),
        s.getReportJson(),
        toPlanView(plan),
        stepsList.stream()
            .map(step ->
                new AgentSessionResponse.StepView(
                    step.getSeq(),
                    step.getType().name(),
                    step.getRole(),
                    step.getContent(),
                    step.getToolName(),
                    step.getToolArgsJson(),
                    step.getToolResultJson(),
                    step.getEvidenceRef(),
                    step.getPolicyDecision(),
                    step.getRiskTier(),
                    step.getCreatedAt()))
            .toList(),
        s.getCreatedAt(),
        s.getEndedAt());
  }

  private static AgentSessionResponse.PlanView toPlanView(AgentPlanEntity p) {
    if (p == null) {
      return null;
    }
    return new AgentSessionResponse.PlanView(
        p.getId(),
        p.getVersion(),
        p.getStatus(),
        p.getRationale(),
        p.getSteps().stream()
            .map(st ->
                new AgentSessionResponse.PlanStepView(
                    st.index(),
                    st.description(),
                    st.expectedTool(),
                    st.expectedParams(),
                    st.status(),
                    st.outcome(),
                    st.evidenceRefs(),
                    st.startedAt(),
                    st.completedAt()))
            .toList(),
        p.getCreatedAt(),
        p.getUpdatedAt(),
        p.getCompletedAt());
  }
}
