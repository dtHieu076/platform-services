package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record JobId(UUID value) {
    public JobId { Objects.requireNonNull(value, "JobId"); }
    public static JobId of(UUID value) { return new JobId(value); }
}
