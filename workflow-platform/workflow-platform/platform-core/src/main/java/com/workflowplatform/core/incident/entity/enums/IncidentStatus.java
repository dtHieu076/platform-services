package com.workflowplatform.core.incident.entity.enums;

import java.util.Locale;

public enum IncidentStatus {
    OPEN,
    RETRYING,
    RESOLVED;

    public String dbValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isResolved() {
        return this == RESOLVED;
    }

    public static IncidentStatus from(String dbValue) {
        if (dbValue == null || dbValue.isBlank()) {
            return OPEN;
        }
        return valueOf(dbValue.trim().toUpperCase(Locale.ROOT));
    }
}