package com.workflowplatform.core.incident.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class IncidentRetryPolicy {
  public void validate(boolean resolved) {
    if (resolved) throw new IllegalStateException("INCIDENT_ALREADY_RESOLVED");
  }
}
