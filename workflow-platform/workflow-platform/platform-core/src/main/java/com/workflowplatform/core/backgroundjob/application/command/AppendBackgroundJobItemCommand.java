package com.workflowplatform.core.backgroundjob.application.command;

public record AppendBackgroundJobItemCommand(java.util.UUID jobId, String itemKey, String status, String errorMessage, java.time.Instant processedAt) {}
