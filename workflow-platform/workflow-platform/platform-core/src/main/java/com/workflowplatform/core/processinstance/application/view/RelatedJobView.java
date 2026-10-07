package com.workflowplatform.core.processinstance.application.view;

import java.util.UUID;

public record RelatedJobView(
    UUID jobId,
    Long zeebeJobKey,
    String status,
    String workerInstanceId,
    Integer retryCount,
    Integer processingDurationMs,
    String errorMessage) {}
