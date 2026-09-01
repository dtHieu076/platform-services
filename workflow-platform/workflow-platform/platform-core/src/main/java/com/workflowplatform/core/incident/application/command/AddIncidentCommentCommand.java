package com.workflowplatform.core.incident.application.command;

public record AddIncidentCommentCommand(java.util.UUID environmentId, java.util.UUID incidentId, String content, java.util.UUID actorId) {}
