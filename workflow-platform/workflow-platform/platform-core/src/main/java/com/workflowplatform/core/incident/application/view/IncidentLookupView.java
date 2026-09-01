package com.workflowplatform.core.incident.application.view;

public record IncidentLookupView(java.util.UUID incidentId, String incidentType, String status, java.time.Instant createdAt) {}
