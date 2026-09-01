package com.workflowplatform.core.incident.domain.policy;

public final class IncidentStateTransitionPolicy {
    public void validateOpen(boolean resolved) { if (resolved) throw new IllegalStateException("INCIDENT_ALREADY_RESOLVED"); }
}
