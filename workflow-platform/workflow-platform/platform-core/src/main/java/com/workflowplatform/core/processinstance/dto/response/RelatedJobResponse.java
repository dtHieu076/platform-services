package com.workflowplatform.core.processinstance.dto.response;

import java.util.UUID;

public record RelatedJobResponse(
    UUID jobId,
    Long zeebeJobKey,
    String topicName,
    String status,
    String workerInstanceId,
    Integer retryCount,
    Integer retryRemaining,
    Integer processingDurationMs,
    String errorMessage) {}
