package com.workflowplatform.core.identityaccess.authentication.dto.response;

public record SsoConnectionTestResponse(boolean success, String message, long latencyMs) {}
