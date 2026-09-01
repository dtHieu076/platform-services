package com.workflowplatform.core.incident.domain.event;

public record IncidentCommentDeletedEvent(java.util.UUID incidentId, java.util.UUID commentId, java.time.Instant occurredAt) {}
