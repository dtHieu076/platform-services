package com.workflowplatform.core.job.application.view;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record JobDetailView(
    UUID id,
    Long zeebeJobKey,
    UUID topicId,
    String topicName,
    UUID processDefinitionId,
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
    String errorDetails,
    Map<String, Object> variables,
    Instant createdAt,
    Instant completedAt) {

    public JobDetailView {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
