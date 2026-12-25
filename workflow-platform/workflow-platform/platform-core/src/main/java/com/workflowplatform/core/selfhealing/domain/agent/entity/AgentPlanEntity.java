package com.workflowplatform.core.selfhealing.domain.agent.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "agent_plans")
@Getter
@Setter
@NoArgsConstructor
public class AgentPlanEntity {

  public static final String STATUS_ACTIVE = "ACTIVE";
  public static final String STATUS_COMPLETED = "COMPLETED";
  public static final String STATUS_ABANDONED = "ABANDONED";
  public static final String STEP_PENDING = "PENDING";
  public static final String STEP_IN_PROGRESS = "IN_PROGRESS";
  public static final String STEP_DONE = "DONE";
  public static final String STEP_FAILED = "FAILED";
  public static final String STEP_SKIPPED = "SKIPPED";

  private static final Set<String> TERMINAL_STEP_STATUSES = Set.of(STEP_DONE, STEP_SKIPPED);

  @Id private UUID id;

  @Column(name = "session_id", nullable = false)
  private UUID sessionId;

  @Column(name = "version", nullable = false)
  private int version;

  @Column(name = "status", nullable = false, length = 16)
  private String status;

  @Column(name = "rationale", columnDefinition = "TEXT")
  private String rationale;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "steps", nullable = false, columnDefinition = "jsonb")
  private List<PlanStep> steps;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record PlanStep(
      int index,
      String description,
      String expectedTool,
      Map<String, Object> expectedParams,
      String status,
      String outcome,
      List<String> evidenceRefs,
      Instant startedAt,
      Instant completedAt) {

    public PlanStep {
      expectedParams = expectedParams == null ? Map.of() : Map.copyOf(expectedParams);
      evidenceRefs = evidenceRefs == null ? List.of() : List.copyOf(evidenceRefs);
      status = status == null ? STEP_PENDING : status;
    }

    public PlanStep withStatus(
        String newStatus, String newOutcome, List<String> newRefs, Instant now) {
      Instant startAt = STEP_IN_PROGRESS.equals(newStatus) && startedAt == null ? now : startedAt;
      Instant endAt =
          isTerminalStatus(newStatus) || STEP_FAILED.equals(newStatus) ? now : completedAt;
      List<String> mergedRefs = (newRefs == null || newRefs.isEmpty()) ? evidenceRefs : newRefs;
      return new PlanStep(
          index,
          description,
          expectedTool,
          expectedParams,
          newStatus,
          newOutcome,
          mergedRefs,
          startAt,
          endAt);
    }

    @JsonIgnore
    public boolean isTerminal() {
      return isTerminalStatus(status);
    }

    private static boolean isTerminalStatus(String s) {
      return TERMINAL_STEP_STATUSES.contains(s);
    }
  }

  public static AgentPlanEntity create(
      UUID sessionId, int version, String rationale, List<PlanStep> steps, Instant now) {
    AgentPlanEntity e = new AgentPlanEntity();
    e.setId(UUID.randomUUID());
    e.setSessionId(sessionId);
    e.setVersion(version);
    e.setStatus(STATUS_ACTIVE);
    e.setRationale(rationale);
    e.setSteps(steps == null ? List.of() : List.copyOf(steps));
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public void updateStep(
      int stepIndex, String newStatus, String outcome, List<String> evidenceRefs, Instant now) {
    requireActive();
    if (stepIndex < 0 || stepIndex >= steps.size()) {
      throw new IllegalArgumentException("STEP_INDEX_OUT_OF_RANGE:" + stepIndex);
    }

    List<PlanStep> next = new ArrayList<>(steps);
    next.set(stepIndex, steps.get(stepIndex).withStatus(newStatus, outcome, evidenceRefs, now));
    this.steps = List.copyOf(next);
    this.updatedAt = now;

    if (next.stream().allMatch(PlanStep::isTerminal)) {
      this.status = STATUS_COMPLETED;
      this.completedAt = now;
    }
  }

  /**
   * Reopen a plan automatically closed when the session was handed off. Do not reopen a plan
   * explicitly abandoned by the agent.
   */
  public boolean reopenAfterMaxStepsResume(Instant now) {
    if (!STATUS_ABANDONED.equals(status)) {
      return false;
    }

    if (rationale != null && rationale.contains("[abandoned]")) {
      return false;
    }

    this.status = STATUS_ACTIVE;
    this.completedAt = null;
    this.updatedAt = now;

    return true;
  }

  public void abandon(String reason, Instant now) {
    requireActive();
    this.status = STATUS_ABANDONED;
    this.rationale =
        (rationale == null ? "" : rationale + "\n")
            + "[abandoned] "
            + (reason == null ? "" : reason);
    this.completedAt = now;
    this.updatedAt = now;
  }

  public void close(boolean success, Instant now) {
    if (!STATUS_ACTIVE.equals(status)) {
      return;
    }
    this.status = success ? STATUS_COMPLETED : STATUS_ABANDONED;
    this.completedAt = now;
    this.updatedAt = now;
  }

  private void requireActive() {
    if (!STATUS_ACTIVE.equals(status)) {
      throw new IllegalStateException("PLAN_NOT_ACTIVE:" + status);
    }
  }
}
