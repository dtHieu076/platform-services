package com.workflowplatform.core.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

public record IncidentCommentResponse(
    UUID id,
    UUID incidentId,
    String content,
    UUID createdBy,
    String createdByName,
    Instant createdAt) {}
