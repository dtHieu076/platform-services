package com.workflowplatform.core.incident.application.view;

public record ResolveIncidentView(java.util.UUID incidentId, String status, java.time.Instant resolvedAt, java.util.UUID resolvedBy) {}
