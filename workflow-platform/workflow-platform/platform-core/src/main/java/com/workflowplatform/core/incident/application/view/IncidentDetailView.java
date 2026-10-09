package com.workflowplatform.core.incident.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IncidentDetailView(
    UUID id,
    Long zeebeIncidentKey,
    UUID processInstanceId,
    String processKey,
    String topicName,
    Long elementInstanceKey,
    String elementId,
    String elementName,
    String incidentType,
    String incidentMessage,
    String status,
    Integer retryAttempts,
    Instant lastRetryAt,
    Instant resolvedAt,
    String resolvedByName,
    String resolutionNote,
    List<IncidentCommentView> comments,
    RelatedJobView relatedJob,
    Instant createdAt) {}
