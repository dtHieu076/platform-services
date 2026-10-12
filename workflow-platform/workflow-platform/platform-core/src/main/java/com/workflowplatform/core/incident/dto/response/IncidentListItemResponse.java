package com.workflowplatform.core.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

public record IncidentListItemResponse(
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
