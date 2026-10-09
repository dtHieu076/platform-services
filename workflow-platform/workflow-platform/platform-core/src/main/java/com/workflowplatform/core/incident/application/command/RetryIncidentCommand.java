package com.workflowplatform.core.incident.application.command;

import java.util.UUID;

public record RetryIncidentCommand(
    UUID environmentId, UUID incidentId, String note, UUID actorId) {}
