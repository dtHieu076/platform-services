package com.workflowplatform.core.selfhealing.dto.request;

import java.util.List;

public record UpdatePolicyConfigRequest(
    Double autoApproveMinConfidence,
    Integer autoApproveMaxBlastRadius,
    Integer maxAttemptsPerFailure,
    Integer verificationWindowSeconds,
    List<String> allowedActions) {}
