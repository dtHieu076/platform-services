package com.workflowplatform.core.selfhealing.domain.incident.entity;

import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationActionType;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationStatus;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "remediation_runs")
@Getter
@Setter
@NoArgsConstructor
public class RemediationRunEntity {

  @Id private UUID id;

  @Column(name = "failure_id", nullable = false)
  private UUID failureId;

  @Enumerated(EnumType.STRING)
  @Column(name = "action_type", nullable = false, length = 32)
  private RemediationActionType actionType;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "params", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> params;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private RemediationStatus status;

  @Column(name = "policy_decision", length = 64)
  private String policyDecision;

  @Column(name = "policy_reason", columnDefinition = "TEXT")
  private String policyReason;

  @Column(name = "approved_by")
  private UUID approvedBy;

  @Column(name = "approved_at")
  private Instant approvedAt;

  @Column(name = "executed_at")
  private Instant executedAt;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "execution_result", columnDefinition = "jsonb")
  private Map<String, Object> executionResult;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "verification_result", columnDefinition = "jsonb")
  private Map<String, Object> verificationResult;

  @Column(name = "verified_at")
  private Instant verifiedAt;

  @Column(name = "attempt_count", nullable = false)
  private int attemptCount;

  @Column(name = "session_id") private UUID sessionId;
@Column(name = "step_id") private UUID stepId;
@JdbcTypeCode(SqlTypes.JSON)
@Column(name = "scope_json", columnDefinition = "jsonb")
private Map<String, Object> scopeJson;

  @Column(name = "idempotency_key", length = 128)
  private String idempotencyKey;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static RemediationRunEntity create(
      UUID failureId,
      RemediationActionType actionType,
      Map<String, Object> params,
      String policyDecision,
      String policyReason,
      String idempotencyKey,
      Instant now) {
    Objects.requireNonNull(failureId, "failureId");
    Objects.requireNonNull(actionType, "actionType");
    RemediationRunEntity e = new RemediationRunEntity();
    e.setId(UUID.randomUUID());
    e.setFailureId(failureId);
    e.setActionType(actionType);
    e.setParams(params == null ? Map.of() : Map.copyOf(params));
    e.setStatus(RemediationStatus.PENDING);
    e.setPolicyDecision(policyDecision);
    e.setPolicyReason(policyReason);
    e.setIdempotencyKey(idempotencyKey);
    e.setAttemptCount(1);
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  /**
   * Sinh idempotency key từ (failureId, actionType, params). Đây là domain logic của run — mỗi run
   * phải có key deterministic theo bộ 3 tham số này, đảm bảo không tạo 2 run trùng khi retry hoặc
   * gọi đồng thời.
   */
  public static String computeIdempotencyKey(
      UUID failureId, RemediationActionType actionType, Map<String, Object> params) {
    String raw =
        failureId + "|" + actionType.name() + "|" + (params == null ? "{}" : params.toString());
    return sha256(raw);
  }

  private static String sha256(String input) {
    try {
      byte[] d =
          MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(d);
    } catch (Exception e) {
      throw new IllegalStateException("IDEMPOTENCY_HASH_FAILED", e);
    }
  }

  public void startVerifying(Instant now) {
    requireStatus(RemediationStatus.SUCCEEDED);
    this.status = RemediationStatus.VERIFYING;
    this.updatedAt = now;
  }

  public void awaitApproval(Instant now) {
    requireStatus(RemediationStatus.PENDING);
    this.status = RemediationStatus.AWAITING_APPROVAL;
    this.updatedAt = now;
  }

  public void approve(UUID approverId, Instant now) {
    if (status != RemediationStatus.PENDING && status != RemediationStatus.AWAITING_APPROVAL) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "SELF_HEALING_CANNOT_APPROVE_" + status);
    }
    this.approvedBy = approverId;
    this.approvedAt = now;
    this.updatedAt = now;
  }

  public void markExecuting(Instant now) {
    if (status != RemediationStatus.PENDING && status != RemediationStatus.AWAITING_APPROVAL) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "SELF_HEALING_CANNOT_EXECUTE_" + status);
    }
    this.status = RemediationStatus.EXECUTING;
    this.executedAt = now;
    this.updatedAt = now;
  }

  public void markSucceeded(Map<String, Object> result, Instant now) {
    requireStatus(RemediationStatus.EXECUTING);
    this.status = RemediationStatus.SUCCEEDED;
    this.executionResult = result == null ? Map.of() : Map.copyOf(result);
    this.updatedAt = now;
  }

  public void markFailed(Map<String, Object> result, Instant now) {
    requireStatus(RemediationStatus.EXECUTING);
    this.status = RemediationStatus.FAILED;
    this.executionResult = result == null ? Map.of() : Map.copyOf(result);
    this.updatedAt = now;
  }

  public void markVerified(Map<String, Object> result, Instant now) {
    requireStatus(RemediationStatus.VERIFYING);
    this.status = RemediationStatus.VERIFIED;
    this.verificationResult = result == null ? Map.of() : Map.copyOf(result);
    this.verifiedAt = now;
    this.updatedAt = now;
  }

  public void markVerificationFailed(Map<String, Object> result, Instant now) {
    requireStatus(RemediationStatus.VERIFYING);
    this.status = RemediationStatus.VERIFICATION_FAILED;
    this.verificationResult = result == null ? Map.of() : Map.copyOf(result);
    this.verifiedAt = now;
    this.updatedAt = now;
  }

  public void escalate(Instant now) {
    if (status.isTerminal()) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "SELF_HEALING_RUN_ALREADY_TERMINAL");
    }
    this.status = RemediationStatus.ESCALATED;
    this.updatedAt = now;
  }

  private void requireStatus(RemediationStatus expected) {
    if (status != expected) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION,
          "SELF_HEALING_INVALID_RUN_TRANSITION_EXPECTED_" + expected + "_GOT_" + status);
    }
  }
}
