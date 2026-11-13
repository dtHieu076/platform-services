package com.workflowplatform.core.selfhealing.domain.incident.enums;

public enum FailureStatus {
    DETECTED,
    INVESTIGATING,
    AWAITING_APPROVAL,
    REMEDIATING,
    VERIFYING,
    RESOLVED,
    ESCALATED;

    public boolean isTerminal() {
        return this == RESOLVED;
    }
}