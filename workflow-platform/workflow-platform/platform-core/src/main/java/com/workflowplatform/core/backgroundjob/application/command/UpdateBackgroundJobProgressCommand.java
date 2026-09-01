package com.workflowplatform.core.backgroundjob.application.command;

public record UpdateBackgroundJobProgressCommand(java.util.UUID jobId, int processedCount, int totalCount) {}
