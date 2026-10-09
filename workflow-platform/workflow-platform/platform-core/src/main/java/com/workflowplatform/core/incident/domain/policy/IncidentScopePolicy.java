package com.workflowplatform.core.incident.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class IncidentScopePolicy {
  public void validateReadable(boolean allowed) {
    if (!allowed) throw new IllegalStateException("ACCESS_DENIED");
  }
}
