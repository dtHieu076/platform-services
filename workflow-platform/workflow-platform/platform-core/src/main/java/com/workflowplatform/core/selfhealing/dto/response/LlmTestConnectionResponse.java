package com.workflowplatform.core.selfhealing.dto.response;

public record LlmTestConnectionResponse(boolean success, long latencyMs, String errorMessage) {}
