package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceIncidentResponse(java.util.UUID incidentId, String errorType, String errorMessage, String status, java.time.Instant createdAt) {}
