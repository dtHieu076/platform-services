package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.util.UUID;

public record RelatedJobResponse(
    UUID jobId,
    Long zeebeJobKey,
    String status,
    String workerInstanceId,
    Integer retryCount,
    Integer processingDurationMs,
    String errorMessage) {}
