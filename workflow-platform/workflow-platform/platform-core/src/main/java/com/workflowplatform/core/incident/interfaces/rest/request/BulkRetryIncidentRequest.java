package com.workflowplatform.core.incident.interfaces.rest.request;

public record BulkRetryIncidentRequest(String status, java.util.UUID processDefinitionId, java.util.UUID topicId, String incidentType, java.time.Instant createdAfter, java.time.Instant createdBefore, String note) {}
