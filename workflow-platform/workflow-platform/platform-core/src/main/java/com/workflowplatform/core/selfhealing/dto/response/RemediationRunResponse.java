package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record RemediationRunResponse(
    UUID id,
    UUID failureId,
    String actionType,
    Map<String, Object> params,
    String status,
    String policyDecision,
    String policyReason,
    UUID approvedBy,
    Instant approvedAt,
    Instant executedAt,
    Map<String, Object> executionResult,
    Map<String, Object> verificationResult,
    Instant verifiedAt,
    int attemptCount,
    Instant createdAt,
    Instant updatedAt) {

  public RemediationRunResponse {
    params = params == null ? Map.of() : Map.copyOf(params);
    executionResult = executionResult == null ? Map.of() : Map.copyOf(executionResult);
    verificationResult = verificationResult == null ? Map.of() : Map.copyOf(verificationResult);
  }
}
