package com.workflowplatform.core.job.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record JobListItemResponse(
    UUID id,
    Long zeebeJobKey,
    String topicName,
    UUID processInstanceId,
    String processKey,
    String businessKey,
    String elementId,
    String elementName,
    String status,
    UUID lockedByServiceId,
    String lockedByServiceName,
    String workerInstanceId,
    Instant lockExpiryTime,
    Integer retryCount,
    Integer retryRemaining,
    Integer processingDurationMs,
    String errorMessage,
    Instant createdAt,
    Instant completedAt) {
}
