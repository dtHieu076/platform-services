package com.workflowplatform.core.incident.application.view;

public record BulkRetryIncidentView(
    String mode, Integer matchedCount, Integer affectedCount, java.util.UUID backgroundJobId) {}
