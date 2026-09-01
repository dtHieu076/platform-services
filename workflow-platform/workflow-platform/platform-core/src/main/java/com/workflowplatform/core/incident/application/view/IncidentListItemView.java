package com.workflowplatform.core.incident.application.view;

public record IncidentListItemView(java.util.UUID id, Long zeebeIncidentKey, java.util.UUID processInstanceId, String processKey, String processName, String topicName, String elementName, String incidentType, String incidentMessage, String status, Integer retryAttempts, java.time.Instant lastRetryAt, java.time.Instant resolvedAt, String resolvedByName, String resolutionNote, java.time.Instant createdAt) {}
