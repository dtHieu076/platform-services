package com.workflowplatform.core.incident.domain.policy;

public final class IncidentRetryPolicy {
    public void validate(boolean resolved) { if (resolved) throw new IllegalStateException("INCIDENT_ALREADY_RESOLVED"); }
}
