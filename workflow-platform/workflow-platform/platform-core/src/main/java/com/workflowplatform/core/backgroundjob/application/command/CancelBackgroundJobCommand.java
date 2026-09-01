package com.workflowplatform.core.backgroundjob.application.command;

public record CancelBackgroundJobCommand(java.util.UUID jobId, String reason, String requestedByEmail) {}
