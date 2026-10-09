package com.workflowplatform.core.incident.application.view;

import java.time.Instant;
import java.util.UUID;

public record RetryIncidentView(UUID incidentId, Integer retryAttempts, Instant lastRetryAt) {}
