package com.workflowplatform.core.incident.interfaces.rest.response;

public record RetryIncidentResponse(java.util.UUID incidentId, Integer retryAttempts, java.time.Instant lastRetryAt) {}
