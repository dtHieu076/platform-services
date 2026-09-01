package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Locale;

public enum IncidentStatus {
    OPEN, RETRYING, RESOLVED;
    public boolean resolved() { return this == RESOLVED; }
    public static IncidentStatus from(String value) { return value == null ? OPEN : valueOf(value.trim().toUpperCase(Locale.ROOT)); }
}
