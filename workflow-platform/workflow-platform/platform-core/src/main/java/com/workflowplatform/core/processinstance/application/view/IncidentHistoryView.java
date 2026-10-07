package com.workflowplatform.core.processinstance.application.view;

import java.time.Instant;
import java.util.UUID;

public record IncidentHistoryView(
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
