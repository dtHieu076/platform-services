package com.workflowplatform.core.incident.application.view;

public record RetryIncidentView(java.util.UUID incidentId, Integer retryAttempts, java.time.Instant lastRetryAt) {}
