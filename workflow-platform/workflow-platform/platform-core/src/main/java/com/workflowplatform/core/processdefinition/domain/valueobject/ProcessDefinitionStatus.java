package com.workflowplatform.core.processdefinition.domain.valueobject;

public enum ProcessDefinitionStatus {
    ACTIVE, SUSPENDED, ARCHIVED;
    public boolean active() { return this == ACTIVE; }
    public boolean archived() { return this == ARCHIVED; }
    public static ProcessDefinitionStatus from(String value) {
        if (value == null || value.isBlank()) return ACTIVE;
        return valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
    }
}
