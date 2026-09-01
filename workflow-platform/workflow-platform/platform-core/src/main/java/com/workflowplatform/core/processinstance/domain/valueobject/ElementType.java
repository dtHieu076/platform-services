package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;

public record ElementType(String value) {
    public ElementType {
        Objects.requireNonNull(value, "elementType");
        if (value != null) {
            value = value.trim();
            if (value.length() < 1 || value.length() > 100) throw new IllegalArgumentException("invalid elementType");
        }
    }
    public static ElementType of(String value) { return new ElementType(value); }
}
