package com.workflowplatform.core.job.application.view;

import java.time.Instant;
import java.util.UUID;

public record JobListItemView(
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
