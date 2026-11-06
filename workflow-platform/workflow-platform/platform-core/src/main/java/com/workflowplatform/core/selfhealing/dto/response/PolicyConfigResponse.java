package com.workflowplatform.core.selfhealing.dto.response;

import java.util.List;

public record PolicyConfigResponse(
    double autoApproveMinConfidence,
    int autoApproveMaxBlastRadius,
    int maxAttemptsPerFailure,
    int verificationWindowSeconds,
    List<String> allowedActions) {
  public PolicyConfigResponse {
    allowedActions = allowedActions == null ? List.of() : List.copyOf(allowedActions);
  }
}
