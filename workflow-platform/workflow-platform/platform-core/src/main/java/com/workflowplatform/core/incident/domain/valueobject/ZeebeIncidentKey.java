package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;

public record ZeebeIncidentKey(Long value) {
    public ZeebeIncidentKey { Objects.requireNonNull(value, "ZeebeIncidentKey"); if (value <= 0) throw new IllegalArgumentException("ZeebeIncidentKey must be positive"); }
    public static ZeebeIncidentKey of(Long value) { return new ZeebeIncidentKey(value); }
}
