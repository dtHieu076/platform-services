package com.workflowplatform.core.incident.application.query;

import java.time.Instant;
import java.util.UUID;

public record ListIncidentsQuery(
    UUID environmentId,
    int page,
    int pageSize,
    String status,
    UUID processDefinitionId,
    UUID topicId,
    String incidentType,
    Instant createdAfter,
    Instant createdBefore,
    String sortBy,
    String sortDir) {}
