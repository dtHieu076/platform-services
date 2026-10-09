package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstanceIncidentView(
    java.util.UUID incidentId,
    String incidentType,
    String incidentMessage,
    String status,
    java.time.Instant createdAt) {}
