package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceIncidentResponse(
    UUID incidentId,
    String incidentType,
    String incidentMessage,
    String status,
    Instant createdAt) {}
