package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstanceIncidentView(java.util.UUID incidentId, String errorType, String errorMessage, String status, java.time.Instant createdAt) {}
