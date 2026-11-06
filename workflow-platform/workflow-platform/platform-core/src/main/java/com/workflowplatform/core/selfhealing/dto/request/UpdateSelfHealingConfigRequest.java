package com.workflowplatform.core.selfhealing.dto.request;

public record UpdateSelfHealingConfigRequest(
    Boolean llmEnabled, String llmModel, Boolean suggestionEnabled) {}
