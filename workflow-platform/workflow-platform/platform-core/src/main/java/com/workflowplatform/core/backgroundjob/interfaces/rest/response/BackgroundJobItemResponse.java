package com.workflowplatform.core.backgroundjob.interfaces.rest.response;

public record BackgroundJobItemResponse(java.util.UUID id, String itemKey, String status, String errorMessage, java.time.Instant processedAt) {}
