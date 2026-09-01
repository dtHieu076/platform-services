package com.workflowplatform.core.incident.domain.event;

public record IncidentRetriedEvent(java.util.UUID incidentId, java.util.UUID actorId, java.time.Instant occurredAt) {}
