package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;
import java.util.UUID;

public record IncidentHistoryResponse(
    UUID incidentId,
    String incidentType,
    String incidentMessage,
    String status,
    Integer retryAttempts,
    Instant resolvedAt,
    String resolutionNote,
    Long elementInstanceKey,
    String elementId,
    String elementName) {}
