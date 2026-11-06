package com.workflowplatform.core.selfhealing.domain.enums;

public enum AgentSessionStatus {
    QUEUED, RUNNING,
    WAITING_APPROVAL, WAITING_OBSERVATION, WAITING_HUMAN,
    COMPLETED, FAILED, CANCELLED;

    public boolean isActive() {
        return this == QUEUED || this == RUNNING
                || this == WAITING_APPROVAL
                || this == WAITING_OBSERVATION
                || this == WAITING_HUMAN;
    }

    public boolean isWaiting() {
        return this == WAITING_APPROVAL
                || this == WAITING_OBSERVATION
                || this == WAITING_HUMAN;
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }
}