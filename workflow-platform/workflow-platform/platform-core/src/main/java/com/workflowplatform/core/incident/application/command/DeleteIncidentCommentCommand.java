package com.workflowplatform.core.incident.application.command;

public record DeleteIncidentCommentCommand(java.util.UUID environmentId, java.util.UUID incidentId, java.util.UUID commentId, java.util.UUID actorId) {}
