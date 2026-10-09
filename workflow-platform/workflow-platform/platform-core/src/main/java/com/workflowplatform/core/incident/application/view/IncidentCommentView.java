package com.workflowplatform.core.incident.application.view;

import java.time.Instant;
import java.util.UUID;

public record IncidentCommentView(
    UUID id,
    UUID incidentId,
    String content,
    UUID createdBy,
    String createdByName,
    Instant createdAt) {}
