package com.workflowplatform.core.identityaccess.authentication.application.view;

public record SsoConnectionTestView(boolean success, String message, long latencyMs) {}
