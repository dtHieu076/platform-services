package com.workflowplatform.core.selfhealing.domain.incident.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "approval_tokens")
@Getter
@Setter
@NoArgsConstructor
public class ApprovalTokenEntity {

  @Id private UUID id;

  @Column(name = "token_hash", nullable = false, unique = true, length = 128)
  private String tokenHash;

  @Column(name = "failure_id", nullable = false)
  private UUID failureId;

  @Column(name = "remediation_run_id", nullable = false)
  private UUID remediationRunId;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "used_at")
  private Instant usedAt;

  @Column(name = "used_by")
  private UUID usedBy;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static ApprovalTokenEntity create(
      String tokenHash, UUID failureId, UUID remediationRunId, Instant expiresAt, Instant now) {
    Objects.requireNonNull(tokenHash, "tokenHash");
    ApprovalTokenEntity e = new ApprovalTokenEntity();
    e.setId(UUID.randomUUID());
    e.setTokenHash(tokenHash);
    e.setFailureId(failureId);
    e.setRemediationRunId(remediationRunId);
    e.setExpiresAt(expiresAt);
    e.setCreatedAt(now);
    return e;
  }

  public boolean isUsable(Instant now) {
    return usedAt == null && expiresAt.isAfter(now);
  }

  public void markUsed(UUID actorId, Instant now) {
    this.usedAt = now;
    this.usedBy = actorId;
  }
}
