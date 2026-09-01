package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;

public record ElementId(String value) {
    public ElementId {
        Objects.requireNonNull(value, "elementId");
        if (value != null) {
            value = value.trim();
            if (value.length() < 1 || value.length() > 255) throw new IllegalArgumentException("invalid elementId");
        }
    }
    public static ElementId of(String value) { return new ElementId(value); }
}
