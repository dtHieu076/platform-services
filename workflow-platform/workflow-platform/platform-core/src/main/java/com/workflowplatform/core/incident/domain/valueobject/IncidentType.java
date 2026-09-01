package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;

public record IncidentType(String value) {
    public IncidentType {
        Objects.requireNonNull(value, "incidentType");
        if (value != null) {
            value = value.trim();
            if (value.length() < 1 || value.length() > 100) throw new IllegalArgumentException("invalid incidentType");
        }
    }
    public static IncidentType of(String value) { return new IncidentType(value); }
}
