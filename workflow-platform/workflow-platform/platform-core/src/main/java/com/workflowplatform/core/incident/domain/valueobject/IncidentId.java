package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record IncidentId(UUID value) {
    public IncidentId { Objects.requireNonNull(value, "IncidentId"); }
    public static IncidentId of(UUID value) { return new IncidentId(value); }
}
