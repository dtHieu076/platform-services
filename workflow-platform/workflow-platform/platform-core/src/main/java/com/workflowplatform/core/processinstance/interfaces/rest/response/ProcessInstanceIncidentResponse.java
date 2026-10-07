package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceIncidentResponse(
    UUID incidentId,
    String incidentType,
    String incidentMessage,
    String status,
    Instant createdAt) {}
