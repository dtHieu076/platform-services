package com.workflowplatform.core.incident.application.command;

public record ResolveIncidentCommand(java.util.UUID environmentId, java.util.UUID incidentId, String resolutionNote, java.util.UUID actorId) {}
