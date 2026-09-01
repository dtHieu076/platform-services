package com.workflowplatform.core.incident.application.query;

public record ListIncidentsQuery(java.util.UUID environmentId, int page, int pageSize, String status, java.util.UUID processDefinitionId, java.util.UUID topicId, String incidentType, java.time.Instant createdAfter, java.time.Instant createdBefore, String sortBy, String sortDir) {}
