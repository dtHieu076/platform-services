package com.workflowplatform.core.incident.interfaces.rest.response;

public record IncidentLookupResponse(java.util.UUID incidentId, String incidentType, String status, java.time.Instant createdAt) {}
