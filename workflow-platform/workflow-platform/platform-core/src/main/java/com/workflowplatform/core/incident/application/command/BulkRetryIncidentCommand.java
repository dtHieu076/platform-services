package com.workflowplatform.core.incident.application.command;

import java.time.Instant;
import java.util.UUID;

public record BulkRetryIncidentCommand(
    UUID environmentId,
    String status,
    UUID processDefinitionId,
    UUID topicId,
    String incidentType,
    Instant createdAfter,
    Instant createdBefore,
    String note,
    UUID actorId) {}
