package com.workflowplatform.core.selfhealing.dto.request;

public record UpdateFeatureFlagRequest(Boolean selfhealingEnabled, Boolean aiEnabled) {}
