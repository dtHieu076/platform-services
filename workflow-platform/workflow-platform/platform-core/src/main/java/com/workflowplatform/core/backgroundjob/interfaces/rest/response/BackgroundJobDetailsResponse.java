package com.workflowplatform.core.backgroundjob.interfaces.rest.response;

public record BackgroundJobDetailsResponse(java.util.UUID id, String jobType, String status, int matchedCount, int affectedCount, int failedCount, double progress, String errorMessage, java.time.Instant createdAt, java.time.Instant startedAt, java.time.Instant completedAt, java.util.Map<String,Object> result) {}
