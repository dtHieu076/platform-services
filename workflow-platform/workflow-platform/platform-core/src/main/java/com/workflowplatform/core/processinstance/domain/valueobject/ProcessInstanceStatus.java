package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Locale;

public enum ProcessInstanceStatus {
    RUNNING, SUSPENDED, COMPLETED, TERMINATED, INCIDENT;
    public boolean ended() { return this == COMPLETED || this == TERMINATED; }
    public boolean running() { return this == RUNNING || this == INCIDENT || this == SUSPENDED; }
    public static ProcessInstanceStatus from(String value) { return value == null ? RUNNING : valueOf(value.trim().toUpperCase(Locale.ROOT)); }
}
