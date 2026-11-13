package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.selfhealing.agents.incident.prompt.AgentPromptBuilder;
import com.workflowplatform.core.selfhealing.api.dto.AgentContracts.AgentSessionResponse;
import com.workflowplatform.core.selfhealing.core.agentruntime.AgentSessionManager;
import com.workflowplatform.core.selfhealing.core.llm.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.domain.agent.entity.*;
import com.workflowplatform.core.selfhealing.domain.agent.enums.*;
import com.workflowplatform.core.selfhealing.domain.catalog.entity.*;
import com.workflowplatform.core.selfhealing.domain.catalog.enums.*;
import com.workflowplatform.core.selfhealing.domain.incident.entity.*;
import com.workflowplatform.core.selfhealing.domain.incident.enums.*;
import com.workflowplatform.core.selfhealing.domain.platform.entity.*;
import com.workflowplatform.core.selfhealing.domain.platform.enums.*;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.selfhealing.service.AgentSessionService;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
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
    return toResponse(session, List.of());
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
