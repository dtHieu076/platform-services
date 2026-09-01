package com.workflowplatform.core.incident.application.command;

public record BulkRetryIncidentCommand(java.util.UUID environmentId, String status, java.util.UUID processDefinitionId, java.util.UUID topicId, String incidentType, java.time.Instant createdAfter, java.time.Instant createdBefore, String note, java.util.UUID actorId) {}
