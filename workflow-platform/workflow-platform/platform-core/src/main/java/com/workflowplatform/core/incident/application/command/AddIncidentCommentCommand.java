package com.workflowplatform.core.incident.application.command;

import java.util.UUID;

public record AddIncidentCommentCommand(
    UUID environmentId, UUID incidentId, String content, UUID actorId) {}
