package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response;

public record SsoConnectionTestResponse(boolean success, String message, long latencyMs) {}
