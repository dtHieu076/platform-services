package com.workflowplatform.core.processinstance.dto.response;

import java.util.UUID;

public record RelatedJobResponse(
    UUID jobId,
    Long zeebeJobKey,
    String status,
    String workerInstanceId,
    Integer retryCount,
    Integer processingDurationMs,
    String errorMessage) {}
