package com.workflowplatform.core.incident.application.view;

import java.time.Instant;
import java.util.UUID;

public record IncidentListItemView(
    UUID id,
    Long zeebeIncidentKey,
    UUID processInstanceId,
    String processKey,
    String processName,
    String topicName,
    String elementName,
    String incidentType,
    String incidentMessage,
    String status,
    Integer retryAttempts,
    Instant lastRetryAt,
    Instant resolvedAt,
    String resolvedByName,
    String resolutionNote,
    Instant createdAt) {}
