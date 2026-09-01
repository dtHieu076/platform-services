package com.workflowplatform.core.incident.interfaces.rest.response;

public record IncidentCommentResponse(java.util.UUID id, java.util.UUID incidentId, String content, java.util.UUID createdBy, String createdByName, java.time.Instant createdAt) {}
