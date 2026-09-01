package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;

public record ElementInstanceKey(Long value) {
    public ElementInstanceKey { Objects.requireNonNull(value, "ElementInstanceKey"); if (value <= 0) throw new IllegalArgumentException("ElementInstanceKey must be positive"); }
    public static ElementInstanceKey of(Long value) { return new ElementInstanceKey(value); }
}
