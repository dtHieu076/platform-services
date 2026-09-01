package com.workflowplatform.core.jobgateway.domain.model;

import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import java.time.Instant;
import java.util.UUID;

public record JobGatewayCommandResult(
        JobKey jobKey,
        String status,
        Integer retryRemaining,
        Boolean incidentCreated,
        UUID incidentId,
        String errorCode,
        Instant occurredAt) {
}
