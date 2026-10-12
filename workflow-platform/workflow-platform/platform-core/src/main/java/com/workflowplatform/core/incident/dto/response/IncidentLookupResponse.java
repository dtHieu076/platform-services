package com.workflowplatform.core.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

public record IncidentLookupResponse(
    UUID incidentId, String incidentType, String status, Instant createdAt) {}
