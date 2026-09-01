package com.workflowplatform.core.backgroundjob.application.result;

public record BackgroundJobWorkerResult(java.util.UUID jobId, int affectedCount, int failedCount, java.util.Map<String,Object> result) {}
