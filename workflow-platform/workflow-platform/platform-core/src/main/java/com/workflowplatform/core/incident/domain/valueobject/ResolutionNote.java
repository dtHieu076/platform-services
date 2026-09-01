package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;

public record ResolutionNote(String value) {
    public ResolutionNote {
        Objects.requireNonNull(value, "resolutionNote");
        if (value != null) {
            value = value.trim();
            if (value.length() < 10 || value.length() > 2000) throw new IllegalArgumentException("invalid resolutionNote");
        }
    }
    public static ResolutionNote of(String value) { return new ResolutionNote(value); }
}
