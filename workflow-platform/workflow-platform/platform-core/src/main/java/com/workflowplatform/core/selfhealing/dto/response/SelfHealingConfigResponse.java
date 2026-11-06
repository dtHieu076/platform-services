package com.workflowplatform.core.selfhealing.dto.response;

public record SelfHealingConfigResponse(
    boolean llmEnabled,
    String llmProvider,
    String llmModel,
    int maxCallsPerHour,
    boolean suggestionEnabled,
    boolean autoRemediationEnabled) {}
