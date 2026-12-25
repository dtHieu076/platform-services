package com.workflowplatform.core.selfhealing.core.agentruntime;

import com.workflowplatform.core.selfhealing.agents.incident.recording.AgentReportRenderer;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentPlanEntity;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentStepEntity;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentSessionStatus;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AutonomyLevel;
import com.workflowplatform.core.selfhealing.domain.agent.enums.StepType;
import com.workflowplatform.core.selfhealing.domain.agent.vo.AgentReport;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.repository.AgentPlanRepository;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;
import com.workflowplatform.core.selfhealing.repository.AgentStepRepository;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.service.FailureLifecycleService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/*
Single writer cho agent_sessions + agent_steps.
Runner/API/ledger đều đi qua đây để seq và state không bị race.
*/

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentSessionManager {

  private final AgentSessionRepository sessions;
  private final AgentStepRepository steps;
  private final FailureRepository failures;
  private final FailureLifecycleService lifecycle;
  private final ClockPort clock;
  private final AgentPlanRepository plans;
  private final AgentReportRenderer reportRenderer;

  @Transactional
  public AgentSessionEntity create(
      FailureEntity failure,
      String mode,
      String trigger,
      AutonomyLevel autonomy,
      UUID providerId,
      String provider,
      String model,
      Map<String, Object> briefing) {
    var existing =
        sessions.findFirstByFailureIdAndStatusInOrderByCreatedAtDesc(
            failure.getId(),
            List.of(
                AgentSessionStatus.QUEUED,
                AgentSessionStatus.RUNNING,
                AgentSessionStatus.WAITING_APPROVAL,
                AgentSessionStatus.WAITING_OBSERVATION,
                AgentSessionStatus.WAITING_HUMAN));
    if (existing.isPresent()) {
      AgentSessionEntity existingSession = existing.get();

      log.warn(
          "agent_session_reused failureId={} sessionId={} status={} trigger={} mode={}",
          failure.getId(),
          existingSession.getId(),
          existingSession.getStatus(),
          existingSession.getTrigger(),
          existingSession.getMode());

      return existingSession;
    }

    AgentSessionEntity session =
        AgentSessionEntity.create(
            failure.getEnvironmentId(),
            failure.getId(),
            mode,
            trigger,
            autonomy,
            providerId,
            provider,
            model,
            briefing,
            clock.now());
    session.setEstimatedManualMinutes(estimateManualMinutes(failure));
    AgentSessionEntity saved = sessions.save(session);
    failures
        .findById(failure.getId())
        .ifPresent(f -> {
          f.setCurrentSessionId(saved.getId());
          f.setUpdatedAt(clock.now());
          failures.save(f);
        });

    lifecycle.transition(
        failure.getId(), FailureStatus.INVESTIGATING, "agent-session-created mode=" + mode, null);

    return saved;
  }

  /** Ghi 1 bước — nguồn duy nhất cấp seq. */
  @Transactional
  public AgentStepEntity appendStep(
      UUID sessionId, StepType type, Consumer<AgentStepEntity> filler) {
    AgentSessionEntity s =
        sessions
            .findById(sessionId)
            .orElseThrow(() -> new IllegalStateException("SESSION_NOT_FOUND"));
    int seq = s.getStepCount() + 1;
    AgentStepEntity step = AgentStepEntity.create(sessionId, seq, type, clock.now());
    if (filler != null) filler.accept(step);
    AgentStepEntity saved = steps.save(step);
    s.setStepCount(seq);

    if (type == StepType.HUMAN_REQUEST || type == StepType.HUMAN_ANSWER) {
      s.recordHumanTouch();
    } else if (type == StepType.TOOL_RESULT
        && step.getPolicyDecision() != null
        && "AUTO".equals(step.getPolicyDecision())) {
      s.recordAutoAction();
    }

    s.touch(clock.now());
    sessions.save(s);
    return saved;
  }

  /** Ghi chú vào working memory của phiên. */
  @Transactional
  public void addNote(UUID sessionId, String text) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.addNote(Map.of("text", text, "at", clock.now().toString()), clock.now());
          sessions.save(s);
        });
  }

  @Transactional
  public AgentPlanEntity savePlan(
      UUID sessionId, String rationale, List<AgentPlanEntity.PlanStep> steps) {
    Instant now = clock.now();

    plans
        .findFirstBySessionIdAndStatusInOrderByVersionDesc(
            sessionId, List.of(AgentPlanEntity.STATUS_ACTIVE))
        .ifPresent(p -> {
          throw new IllegalStateException(
              "ACTIVE_PLAN_EXISTS: call abandon_plan first, planId=" + p.getId());
        });

    int nextVersion =
        plans
            .findFirstBySessionIdOrderByVersionDesc(sessionId)
            .map(p -> p.getVersion() + 1)
            .orElse(1);

    return plans.save(AgentPlanEntity.create(sessionId, nextVersion, rationale, steps, now));
  }

  @Transactional
  public AgentPlanEntity updatePlanStep(
      UUID sessionId, int stepIndex, String status, String outcome, List<String> evidenceRefs) {
    AgentPlanEntity plan = requireActivePlan(sessionId);
    plan.updateStep(stepIndex, status, outcome, evidenceRefs, clock.now());
    return plans.save(plan);
  }

  @Transactional
  public AgentPlanEntity abandonPlan(UUID sessionId, String reason) {
    AgentPlanEntity plan = requireActivePlan(sessionId);
    plan.abandon(reason, clock.now());
    return plans.save(plan);
  }

  public Optional<AgentPlanEntity> findActivePlan(UUID sessionId) {
    return plans.findFirstBySessionIdAndStatusInOrderByVersionDesc(
        sessionId, List.of(AgentPlanEntity.STATUS_ACTIVE));
  }

  private AgentPlanEntity requireActivePlan(UUID sessionId) {
    return findActivePlan(sessionId).orElseThrow(() -> new IllegalStateException("NO_ACTIVE_PLAN"));
  }

  private void closeActivePlan(UUID sessionId, boolean success) {
    findActivePlan(sessionId)
        .ifPresent(p -> {
          p.close(success, clock.now());
          plans.save(p);
        });
  }

  @Transactional
  public List<AgentSessionEntity> claimBatch(int limit, String owner, int leaseSeconds) {
    Instant now = clock.now();
    var page = org.springframework.data.domain.PageRequest.of(0, limit);

    List<AgentSessionEntity> candidates =
        sessions.claimCandidates(AgentSessionStatus.QUEUED, now, page);
    List<AgentSessionEntity> claimed = new ArrayList<>();

    for (AgentSessionEntity s : candidates) {
      if (s.getStatus() != AgentSessionStatus.QUEUED) {
        log.warn(
            "agent_session_claim_skipped sessionId={} expectedStatus={} actualStatus={}",
            s.getId(),
            AgentSessionStatus.QUEUED,
            s.getStatus());
        continue;
      }

      s.setStatus(AgentSessionStatus.RUNNING);
      s.setLeaseOwner(owner);
      s.setLeaseUntil(now.plusSeconds(leaseSeconds));
      s.setStartedAt(s.getStartedAt() == null ? now : s.getStartedAt());
      s.touch(now);

      claimed.add(sessions.save(s));
    }

    return claimed;
  }

  @Transactional
  public void renewLease(UUID sessionId, int leaseSeconds) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setLeaseUntil(clock.now().plusSeconds(leaseSeconds));
          s.touch(clock.now());
          sessions.save(s);
        });
  }

  @Transactional
  public void waitApproval(UUID sessionId, UUID runId, String reason) {
    updateStatus(
        sessionId,
        AgentSessionStatus.WAITING_APPROVAL,
        session -> {
          session.setWaitingOn(runId);
          session.setWaitingReason(reason);
        });
    projectFailure(sessionId, FailureStatus.AWAITING_APPROVAL, reason);
  }

  @Transactional
  public void waitObservation(UUID sessionId, Instant resumeAt, String reason) {
    updateStatus(
        sessionId,
        AgentSessionStatus.WAITING_OBSERVATION,
        session -> {
          session.setResumeAt(resumeAt);
          session.setWaitingReason(reason);
        });
    projectFailure(sessionId, FailureStatus.VERIFYING, reason);
  }

  @Transactional
  public void waitHuman(UUID sessionId, String question, List<String> options) {
    // Lưu câu hỏi như một step để UI hiển thị và audit
    appendStep(
        sessionId,
        StepType.SYSTEM_NOTE,
        step -> {
          step.setRole("system");
          step.setContent(
              "[ASK_HUMAN] "
                  + question
                  + (options == null || options.isEmpty() ? "" : " options=" + options));
        });
    updateStatus(
        sessionId,
        AgentSessionStatus.WAITING_HUMAN,
        session -> {
          session.setWaitingOn(UUID.randomUUID());
          session.setWaitingReason(question);
        });
  }

  @Transactional
  public void wake(UUID sessionId, String reason) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          if (s.getStatus().isWaiting()) {
            s.setStatus(AgentSessionStatus.QUEUED);
            s.setResumeAt(clock.now());
            s.setWaitingOn(null);
            s.setWaitingReason(null);
            s.setLeaseOwner(null);
            s.setLeaseUntil(null);
            s.touch(clock.now());
            sessions.save(s);
            log.info("agent_session_woken session={} reason={}", sessionId, reason);
          }
        });
  }

  @Transactional
  public AgentSessionEntity resumeQueuedSessionImmediately(UUID sessionId, UUID actorId) {
    AgentSessionEntity session =
        sessions
            .findById(sessionId)
            .orElseThrow(() -> new IllegalStateException("SESSION_NOT_FOUND"));

    Instant now = clock.now();

    if (session.getStatus() != AgentSessionStatus.QUEUED) {
      log.info(
          "agent_manual_resume_skipped sessionId={} actorId={} status={} reason=NOT_QUEUED",
          sessionId,
          actorId,
          session.getStatus());

      return session;
    }

    Instant previousResumeAt = session.getResumeAt();

    if (previousResumeAt == null || !previousResumeAt.isAfter(now)) {
      log.info(
          "agent_manual_resume_skipped sessionId={} actorId={} resumeAt={} reason=NOT_DEFERRED",
          sessionId,
          actorId,
          previousResumeAt);

      return session;
    }

    session.setResumeAt(now);
    session.setWaitingOn(null);
    session.setWaitingReason(null);
    session.setLeaseOwner(null);
    session.setLeaseUntil(null);
    session.touch(now);

    AgentSessionEntity resumed = sessions.save(session);

    log.warn(
        "agent_session_manual_resumed sessionId={} actorId={} previousResumeAt={} resumeAt={}",
        sessionId,
        actorId,
        previousResumeAt,
        resumed.getResumeAt());

    return resumed;
  }

  @Transactional
  public AgentSessionEntity resumeAfterMaxSteps(UUID sessionId, UUID actorId) {

    AgentSessionEntity session =
        sessions
            .findById(sessionId)
            .orElseThrow(() -> new IllegalStateException("SESSION_NOT_FOUND"));

    // Idempotent: repeated requests must not create another resume operation.
    if (session.getStatus() == AgentSessionStatus.QUEUED
        || session.getStatus() == AgentSessionStatus.RUNNING) {
      return session;
    }

    // Only resume sessions that were handed off after MAX_STEPS_REACHED.
    if (session.getStatus() != AgentSessionStatus.COMPLETED
        || session.getOutcome() != AgentOutcome.HANDED_OFF) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "SESSION_NOT_RESUMABLE");
    }

    boolean stoppedByMaxSteps =
        steps.findBySessionIdOrderBySeqAsc(sessionId).stream()
            .filter(step -> step.getType() == StepType.SYSTEM_NOTE)
            .map(AgentStepEntity::getContent)
            .filter(content -> content != null)
            .anyMatch(content -> content.contains("Mã lý do: MAX_STEPS_REACHED"));

    if (!stoppedByMaxSteps) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "SESSION_NOT_STOPPED_BY_MAX_STEPS");
    }

    FailureEntity failure =
        failures
            .findById(session.getFailureId())
            .orElseThrow(() -> new IllegalStateException("FAILURE_NOT_FOUND"));

    if (failure.getStatus() == FailureStatus.RESOLVED) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "FAILURE_ALREADY_RESOLVED");
    }

    // Prevent two active agent sessions from handling the same Failure.
    List<AgentSessionStatus> activeStatuses =
        List.of(
            AgentSessionStatus.QUEUED,
            AgentSessionStatus.RUNNING,
            AgentSessionStatus.WAITING_APPROVAL,
            AgentSessionStatus.WAITING_OBSERVATION,
            AgentSessionStatus.WAITING_HUMAN);

    boolean anotherActiveSession =
        sessions
            .findFirstByFailureIdAndStatusInOrderByCreatedAtDesc(
                session.getFailureId(), activeStatuses)
            .filter(other -> !other.getId().equals(sessionId))
            .isPresent();

    if (anotherActiveSession) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "ANOTHER_ACTIVE_SESSION_EXISTS");
    }

    Instant now = clock.now();

    // Reopen Failure lifecycle.
    if (failure.getStatus() == FailureStatus.ESCALATED) {
      lifecycle.transition(
          failure.getId(),
          FailureStatus.INVESTIGATING,
          "agent-session-resumed-after-MAX_STEPS_REACHED",
          actorId);
    } else if (failure.getStatus() != FailureStatus.INVESTIGATING) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION,
          "FAILURE_NOT_RESUMABLE_" + failure.getStatus());
    }

    // Restore the automatically closed plan, if available.
    plans
        .findFirstBySessionIdOrderByVersionDesc(sessionId)
        .ifPresent(plan -> {
          if (plan.reopenAfterMaxStepsResume(now)) {
            plans.save(plan);
          }
        });

    // Requeue the same session. Preserve previous history and counters.
    session.setStatus(AgentSessionStatus.QUEUED);
    session.setOutcome(null);
    session.setReportJson(null);
    session.setReportMarkdown(null);
    session.setEndedAt(null);

    session.setResumeAt(now);
    session.setWaitingOn(null);
    session.setWaitingReason(null);
    session.setLeaseOwner(null);
    session.setLeaseUntil(null);

    session.touch(now);

    AgentSessionEntity resumed = sessions.save(session);

    // Add an audit/history record and guide the LLM to continue, not restart.
    appendStep(
        sessionId,
        StepType.SYSTEM_NOTE,
        step -> {
          step.setRole("system");
          step.setContent(
              "[AGENT_RESUMED] Continued the existing investigation after "
                  + "MAX_STEPS_REACHED. Preserve previous evidence and completed actions. "
                  + "Do not repeat actions already confirmed as executed. "
                  + "Continue from the remaining unresolved work.");
        });

    log.warn(
        "agent_session_resumed sessionId={} failureId={} actorId={} reason=MAX_STEPS_REACHED",
        sessionId,
        session.getFailureId(),
        actorId);

    return sessions.findById(sessionId).orElse(resumed);
  }

  public void retryLater(UUID sessionId, Duration backoff, String reason) {
    retryLater(sessionId, backoff, reason, true);
  }

  /**
   * countAsFailure=false cho 429: rate limit không phải lỗi của session. Không tăng
   * transientFailures để không đốt budget "3 lần fail là fail hẳn".
   */
  @Transactional
  public void retryLater(UUID sessionId, Duration backoff, String reason, boolean countAsFailure) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          if (countAsFailure) s.setTransientFailures(s.getTransientFailures() + 1);
          s.setStatus(AgentSessionStatus.QUEUED);
          s.setResumeAt(clock.now().plus(backoff));
          s.setWaitingReason(reason);
          s.setLeaseOwner(null);
          s.setLeaseUntil(null);
          s.touch(clock.now());
          sessions.save(s);
        });
  }

  @Transactional
  public void fail(UUID sessionId, String reason) {
    try {
      appendStep(
          sessionId,
          StepType.SYSTEM_NOTE,
          step -> {
            step.setRole("system");
            step.setContent("[AGENT_FAILED] " + (reason == null ? "unknown" : reason));
          });
    } catch (RuntimeException ex) {
      log.warn("agent_fail_note_failed sessionId={} error={}", sessionId, ex.getMessage());
    }

    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setStatus(AgentSessionStatus.FAILED);
          s.setEndedAt(clock.now());
          s.setLeaseOwner(null);
          s.setLeaseUntil(null);
          s.touch(clock.now());
          sessions.save(s);
        });
    closeActivePlan(sessionId, false);
    projectFailure(sessionId, FailureStatus.ESCALATED, reason);
  }

  @Transactional
  public void cancel(UUID sessionId, String reason) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          if (!s.getStatus().isTerminal()) {
            s.setStatus(AgentSessionStatus.CANCELLED);
            s.setEndedAt(clock.now());
            s.touch(clock.now());
            sessions.save(s);
          }
        });
    closeActivePlan(sessionId, false);
  }

  @Transactional
  public void complete(UUID sessionId, AgentReport report) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setStatus(AgentSessionStatus.COMPLETED);
          s.setOutcome(report.outcome());
          s.setReportJson(toMap(report));
          s.setEndedAt(clock.now());
          s.setLeaseOwner(null);
          s.setLeaseUntil(null);

          failures
              .findById(s.getFailureId())
              .ifPresent(f -> {
                try {
                  s.setReportMarkdown(reportRenderer.renderMarkdown(s, f, report));
                } catch (RuntimeException ex) {
                  // best-effort: không làm fail complete nếu render lỗi
                }
              });

          s.touch(clock.now());
          sessions.save(s);
        });

    closeActivePlan(sessionId, report.outcome().isSuccess());

    FailureStatus target =
        report.outcome().isSuccess() ? FailureStatus.RESOLVED : FailureStatus.ESCALATED;
    projectFailure(sessionId, target, "agent-outcome:" + report.outcome());
  }

  @Transactional
  public List<String> freezeTools(UUID sessionId, List<String> names) {
    AgentSessionEntity s =
        sessions
            .findById(sessionId)
            .orElseThrow(() -> new IllegalStateException("SESSION_NOT_FOUND"));
    if (s.getFrozenToolsJson() != null && !s.getFrozenToolsJson().isEmpty())
      return s.getFrozenToolsJson();
    s.setFrozenToolsJson(List.copyOf(names));
    s.touch(clock.now());
    sessions.saveAndFlush(s);
    return s.getFrozenToolsJson();
  }

  @Transactional
  public void setCompactedUntil(UUID sessionId, int seq) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setCompactedUntilSeq(seq);
          s.touch(clock.now());
          sessions.save(s);
        });
  }

  /** Cộng token qua single-writer, tránh lệch @Version khi runner giữ entity cũ. */
  @Transactional
  public void addUsage(UUID sessionId, int prompt, int completion, int cached) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setTokensPrompt(s.getTokensPrompt() + prompt);
          s.setTokensCompletion(s.getTokensCompletion() + completion);
          s.setTokensCached(s.getTokensCached() + cached);
          sessions.save(s);
        });
  }

  /** F9: mutation qua single-writer — tránh save() trên entity stale (bug @Version latent). */
  @Transactional
  public void incrementWriteCount(UUID sessionId) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setWriteCount(s.getWriteCount() + 1);
          s.touch(clock.now());
          sessions.save(s);
        });
  }

  @Transactional
  public void incrementStrikes(UUID sessionId) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setStrikes(s.getStrikes() + 1);
          s.touch(clock.now());
          sessions.save(s);
        });
  }

  @Transactional
  public void incrementFinishRejections(UUID sessionId) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setFinishRejections(s.getFinishRejections() + 1);
          s.touch(clock.now());
          sessions.save(s);
        });
  }

  // --- helpers ---

  private void updateStatus(
      UUID sessionId, AgentSessionStatus newStatus, Consumer<AgentSessionEntity> mutator) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          s.setStatus(newStatus);
          mutator.accept(s);
          s.setLeaseOwner(null);
          s.setLeaseUntil(null);
          s.touch(clock.now());
          sessions.save(s);
        });
  }

  private void projectFailure(UUID sessionId, FailureStatus target, String reason) {
    sessions
        .findById(sessionId)
        .ifPresent(s -> {
          try {
            lifecycle.transition(s.getFailureId(), target, reason, null);
          } catch (BusinessException ex) {
            log.warn(
                "failure_transition_skipped session={} target={} reason={}",
                sessionId,
                target,
                ex.getMessage());
          }
        });
  }

  private Map<String, Object> toMap(AgentReport r) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("outcome", r.outcome().name());
    m.put("summary", r.summary());
    m.put(
        "rootCause",
        Map.of(
            "summary", r.rootCause().summary(),
            "evidenceRefs", r.rootCause().evidenceRefs()));
    m.put("actionsTaken", r.actionsTaken());
    m.put("verification", r.verification());
    m.put("followUp", r.followUp());
    if (r.catalogSuggestion() != null) {
      m.put(
          "catalogSuggestion",
          Map.of(
              "code", r.catalogSuggestion().code(),
              "matchConditions", r.catalogSuggestion().matchConditions(),
              "businessMeaning", r.catalogSuggestion().businessMeaning(),
              "severity", r.catalogSuggestion().severity(),
              "handlingPlan", r.catalogSuggestion().handlingPlan(),
              "playbook", r.catalogSuggestion().playbook()));
    }
    return m;
  }

  private static int estimateManualMinutes(FailureEntity failure) {
    int base =
        switch (failure.getType()) {
          case JOB_FAILED -> 5;
          case INCIDENT -> 10;
          case STUCK -> 15;
          case WORKER_SILENT -> 20;
        };
    int severityBonus =
        failure.getSeverity() == null
            ? 0
            : switch (failure.getSeverity()) {
              case LOW -> 0;
              case MEDIUM -> 5;
              case HIGH -> 10;
              case CRITICAL -> 20;
            };
    int instanceBonus = Math.min(30, failure.getAffectedInstanceCount() * 2);
    return base + severityBonus + instanceBonus;
  }
}
