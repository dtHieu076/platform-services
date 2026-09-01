package com.workflowplatform.core.identityaccess.authentication.application.command;

public record CleanupExpiredAuthenticationStateCommand(java.time.Instant now) {}
