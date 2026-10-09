package com.workflowplatform.core.incident.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class IncidentStateTransitionPolicy {
  public void validateOpen(boolean resolved) {
    if (resolved) throw new IllegalStateException("INCIDENT_ALREADY_RESOLVED");
  }
}
