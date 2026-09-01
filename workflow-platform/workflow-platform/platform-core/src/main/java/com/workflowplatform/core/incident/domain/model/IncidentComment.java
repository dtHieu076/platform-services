package com.workflowplatform.core.incident.domain.model;

import com.workflowplatform.core.incident.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record IncidentComment(IncidentCommentId id, IncidentId incidentId, CommentContent content, UUID createdBy, Instant createdAt) {
    public static IncidentComment create(UUID incidentId, String content, UUID createdBy, Instant now) { return new IncidentComment(IncidentCommentId.of(UUID.randomUUID()), IncidentId.of(incidentId), CommentContent.of(content), createdBy, now); }
}
