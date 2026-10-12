package com.workflowplatform.core.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ResolveIncidentResponse(
    UUID incidentId, String status, Instant resolvedAt, UUID resolvedBy) {}
