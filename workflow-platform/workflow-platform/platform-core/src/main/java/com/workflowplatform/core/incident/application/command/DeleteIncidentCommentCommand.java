package com.workflowplatform.core.incident.application.command;

import java.util.UUID;

public record DeleteIncidentCommentCommand(
    UUID environmentId, UUID incidentId, UUID commentId, UUID actorId) {}
