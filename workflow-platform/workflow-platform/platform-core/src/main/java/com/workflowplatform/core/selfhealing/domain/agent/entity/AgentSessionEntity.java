package com.workflowplatform.core.selfhealing.domain.agent.entity;

import com.workflowplatform.core.selfhealing.domain.agent.enums.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "agent_sessions")
@Getter
@Setter
@NoArgsConstructor
public class AgentSessionEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "failure_id", nullable = false)
  private UUID failureId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private AgentSessionStatus status;

  @Column(name = "mode", nullable = false, length = 16)
  private String mode; // AGENT | PLAYBOOK

  @Column(name = "trigger_source", nullable = false, length = 16)
  private String trigger; // AUTO | MANUAL

  @Column(name = "provider_snapshot_id")
  private UUID providerSnapshotId;

  @Column(name = "provider_snapshot", length = 64)
  private String providerSnapshot;

  @Column(name = "model_snapshot", length = 128)
  private String modelSnapshot;

  @Enumerated(EnumType.STRING)
  @Column(name = "autonomy_level", nullable = false, length = 8)
  private AutonomyLevel autonomyLevel;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "briefing_json", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> briefingJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "notes_json", nullable = false, columnDefinition = "jsonb")
  private List<Map<String, Object>> notesJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "success_criteria_json", columnDefinition = "jsonb")
  private List<Map<String, Object>> successCriteriaJson;

  @Column(name = "step_count", nullable = false)
  private int stepCount;

  @Column(name = "tokens_prompt", nullable = false)
  private long tokensPrompt;

  @Column(name = "tokens_completion", nullable = false)
  private long tokensCompletion;

  @Column(name = "tokens_cached", nullable = false)
  private long tokensCached;

  @Column(name = "compacted_until_seq", nullable = false)
  private int compactedUntilSeq;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "frozen_tools_json", columnDefinition = "jsonb")
  private List<String> frozenToolsJson;

  @Column(name = "write_count", nullable = false)
  private int writeCount;

  @Column(name = "estimated_manual_minutes")
  private Integer estimatedManualMinutes;

  @Column(name = "human_touches_count", nullable = false)
  private int humanTouchesCount;

  @Column(name = "auto_actions_count", nullable = false)
  private int autoActionsCount;

  @Column(name = "report_markdown", columnDefinition = "TEXT")
  private String reportMarkdown;

  @Column(name = "resume_at")
  private Instant resumeAt;

  @Column(name = "waiting_on")
  private UUID waitingOn;

  @Column(name = "waiting_reason", columnDefinition = "TEXT")
  private String waitingReason;

  @Column(name = "lease_owner", length = 128)
  private String leaseOwner;

  @Column(name = "lease_until")
  private Instant leaseUntil;

  @Column(name = "transient_failures", nullable = false)
  private int transientFailures;

  @Column(name = "finish_rejections", nullable = false)
  private int finishRejections;

  @Column(name = "strikes", nullable = false)
  private int strikes;

  @Enumerated(EnumType.STRING)
  @Column(name = "outcome", length = 32)
  private AgentOutcome outcome;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "report_json", columnDefinition = "jsonb")
  private Map<String, Object> reportJson;

  @Column(name = "started_at")
  private Instant startedAt;

  @Column(name = "ended_at")
  private Instant endedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  public static AgentSessionEntity create(
      UUID envId,
      UUID failureId,
      String mode,
      String trigger,
      AutonomyLevel autonomy,
      UUID providerId,
      String provider,
      String model,
      Map<String, Object> briefing,
      Instant now) {
    Objects.requireNonNull(envId);
    Objects.requireNonNull(failureId);
    AgentSessionEntity e = new AgentSessionEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(envId);
    e.setFailureId(failureId);
    e.setMode(mode);
    e.setTrigger(trigger);
    e.setAutonomyLevel(autonomy);
    e.setProviderSnapshotId(providerId);
    e.setProviderSnapshot(provider);
    e.setModelSnapshot(model);
    e.setBriefingJson(briefing == null ? Map.of() : Map.copyOf(briefing));
    e.setNotesJson(new ArrayList<>());
    e.setStatus(AgentSessionStatus.QUEUED);
    e.setEstimatedManualMinutes(null);
    e.setHumanTouchesCount(0);
    e.setAutoActionsCount(0);
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public void addNote(Map<String, Object> note, Instant now) {
    if (notesJson == null) notesJson = new ArrayList<>();
    notesJson.add(Map.copyOf(note));
    this.updatedAt = now;
  }

  public void touch(Instant now) {
    this.updatedAt = now;
  }

  public void recordHumanTouch() {
    this.humanTouchesCount++;
  }

  public void recordAutoAction() {
    this.autoActionsCount++;
  }
}
