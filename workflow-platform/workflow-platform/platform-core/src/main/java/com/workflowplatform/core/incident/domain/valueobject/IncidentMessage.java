package com.workflowplatform.core.incident.domain.valueobject;

public record IncidentMessage(String value) {
    public IncidentMessage {
        if (value != null) {
            value = value.trim();
            if (value.length() > 4000) {
                throw new IllegalArgumentException("invalid incidentMessage");
            }
        }
    }

    public static IncidentMessage of(String value) {
        return new IncidentMessage(value);
    }
}