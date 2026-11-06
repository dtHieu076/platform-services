package com.workflowplatform.core.selfhealing.dto.mapper;

import com.workflowplatform.core.selfhealing.domain.entity.RemediationRunEntity;
import com.workflowplatform.core.selfhealing.dto.response.RemediationRunResponse;

public final class RemediationRunMapper {

  private RemediationRunMapper() {}

  public static RemediationRunResponse toResponse(RemediationRunEntity e) {
    if (e == null) return null;
    return new RemediationRunResponse(
        e.getId(),
        e.getFailureId(),
        e.getActionType() == null ? null : e.getActionType().name(),
        e.getParams(),
        e.getStatus() == null ? null : e.getStatus().name(),
        e.getPolicyDecision(),
        e.getPolicyReason(),
        e.getApprovedBy(),
        e.getApprovedAt(),
        e.getExecutedAt(),
        e.getExecutionResult(),
        e.getVerificationResult(),
        e.getVerifiedAt(),
        e.getAttemptCount(),
        e.getCreatedAt(),
        e.getUpdatedAt());
  }
}
