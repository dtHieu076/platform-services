package com.workflowplatform.core.backgroundjob.application.command;

public record MarkBackgroundJobCompletedCommand(java.util.UUID jobId, java.util.Map<String,Object> result) {}
