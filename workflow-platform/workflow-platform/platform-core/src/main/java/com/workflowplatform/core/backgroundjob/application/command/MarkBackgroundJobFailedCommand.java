package com.workflowplatform.core.backgroundjob.application.command;

public record MarkBackgroundJobFailedCommand(java.util.UUID jobId, String errorMessage) {}
