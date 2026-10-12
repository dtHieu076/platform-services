package com.workflowplatform.core.incident.dto.response;

import java.util.UUID;

public record BulkRetryIncidentResponse(
    String mode, Integer matchedCount, Integer affectedCount, UUID backgroundJobId) {}
