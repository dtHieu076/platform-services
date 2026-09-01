package com.workflowplatform.core.backgroundjob.application.command;

public record MarkBackgroundJobCancelledCommand(java.util.UUID jobId, String reason) {}
