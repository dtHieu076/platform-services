package com.workflowplatform.core.incident.application.command;

import java.util.UUID;

public record ResolveIncidentCommand(
    UUID environmentId, UUID incidentId, String resolutionNote, UUID actorId) {}
