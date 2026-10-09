package com.workflowplatform.core.incident.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class IncidentResolvePolicy {
  public void validate(boolean resolved, String note) {
    if (resolved) throw new IllegalStateException("INCIDENT_ALREADY_RESOLVED");
    if (note == null || note.trim().length() < 10)
      throw new IllegalArgumentException("RESOLUTION_NOTE_REQUIRED");
  }
}
