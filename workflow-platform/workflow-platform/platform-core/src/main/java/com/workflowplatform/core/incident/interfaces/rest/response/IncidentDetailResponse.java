package com.workflowplatform.core.incident.interfaces.rest.response;

public record IncidentDetailResponse(java.util.UUID id, Long zeebeIncidentKey, java.util.UUID processInstanceId, String processKey, String topicName, Long elementInstanceKey, String elementId, String elementName, String incidentType, String incidentMessage, String status, Integer retryAttempts, java.time.Instant lastRetryAt, java.time.Instant resolvedAt, String resolvedByName, String resolutionNote, java.util.List<IncidentCommentResponse> comments, RelatedJobResponse relatedJob, java.time.Instant createdAt) {}
