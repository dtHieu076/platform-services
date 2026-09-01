package com.workflowplatform.core.incident.application.command;

public record RetryIncidentCommand(java.util.UUID environmentId, java.util.UUID incidentId, String note, java.util.UUID actorId) {}
