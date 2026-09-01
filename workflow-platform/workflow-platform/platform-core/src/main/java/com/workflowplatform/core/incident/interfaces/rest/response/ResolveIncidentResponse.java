package com.workflowplatform.core.incident.interfaces.rest.response;

public record ResolveIncidentResponse(java.util.UUID incidentId, String status, java.time.Instant resolvedAt, java.util.UUID resolvedBy) {}
