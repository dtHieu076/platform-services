package com.workflowplatform.core.incident.dto.request;

import java.time.Instant;
import java.util.UUID;

public record BulkRetryIncidentRequest(
    String status,
    UUID processDefinitionId,
    UUID topicId,
    String incidentType,
    Instant createdAfter,
    Instant createdBefore,
    String note) {}
