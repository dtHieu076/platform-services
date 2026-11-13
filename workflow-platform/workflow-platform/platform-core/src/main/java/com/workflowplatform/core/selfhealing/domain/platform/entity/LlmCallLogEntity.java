package com.workflowplatform.core.selfhealing.domain.platform.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.selfhealing.domain.platform.enums.LlmCallOutcome;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "llm_call_logs")
@Getter
@Setter
@NoArgsConstructor
public class LlmCallLogEntity {

  @Id private UUID id;

  @Column(name = "environment_id")
  private UUID environmentId;

  @Column(name = "purpose", nullable = false, length = 64)
  private String purpose;

  @Column(name = "provider", length = 64)
  private String provider;

  @Column(name = "model", length = 128)
  private String model;

  @Column(name = "prompt_tokens")
  private Integer promptTokens;

  @Column(name = "completion_tokens")
  private Integer completionTokens;

  @Column(name = "latency_ms")
  private Integer latencyMs;

  @Enumerated(EnumType.STRING)
  @Column(name = "outcome", nullable = false, length = 32)
  private LlmCallOutcome outcome;

  @Column(name = "failure_id")
  private UUID failureId;

  @Column(name = "redacted_prompt_hash", length = 64)
  private String redactedPromptHash;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  public static LlmCallLogEntity create(
      UUID environmentId,
      String purpose,
      String provider,
      String model,
      Integer promptTokens,
      Integer completionTokens,
      Integer latencyMs,
      LlmCallOutcome outcome,
      UUID failureId,
      String redactedPromptHash,
      Instant now) {
    Objects.requireNonNull(outcome, "outcome");
    LlmCallLogEntity e = new LlmCallLogEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(environmentId);
    e.setPurpose(purpose);
    e.setProvider(provider);
    e.setModel(model);
    e.setPromptTokens(promptTokens);
    e.setCompletionTokens(completionTokens);
    e.setLatencyMs(latencyMs);
    e.setOutcome(outcome);
    e.setFailureId(failureId);
    e.setRedactedPromptHash(redactedPromptHash);
    e.setOccurredAt(now);
    return e;
  }
}
