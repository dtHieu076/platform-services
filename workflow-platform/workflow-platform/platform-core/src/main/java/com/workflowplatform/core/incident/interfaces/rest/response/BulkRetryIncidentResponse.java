package com.workflowplatform.core.incident.interfaces.rest.response;

public record BulkRetryIncidentResponse(String mode, Integer matchedCount, Integer affectedCount, java.util.UUID backgroundJobId) {}
