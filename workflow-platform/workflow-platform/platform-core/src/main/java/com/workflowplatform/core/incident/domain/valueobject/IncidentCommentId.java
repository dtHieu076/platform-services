package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record IncidentCommentId(UUID value) {
    public IncidentCommentId { Objects.requireNonNull(value, "IncidentCommentId"); }
    public static IncidentCommentId of(UUID value) { return new IncidentCommentId(value); }
}
