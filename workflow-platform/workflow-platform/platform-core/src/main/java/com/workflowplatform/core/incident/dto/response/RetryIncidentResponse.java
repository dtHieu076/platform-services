package com.workflowplatform.core.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

public record RetryIncidentResponse(UUID incidentId, Integer retryAttempts, Instant lastRetryAt) {}
