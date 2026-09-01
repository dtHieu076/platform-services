package com.workflowplatform.core.incident.application.view;

public record IncidentCommentView(java.util.UUID id, java.util.UUID incidentId, String content, java.util.UUID createdBy, String createdByName, java.time.Instant createdAt) {}
