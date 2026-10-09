package com.workflowplatform.core.processdefinition.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class BpmnDiffPolicy {
  public void validateComparable(int fromVersion, int toVersion) {
    if (fromVersion == toVersion) throw new IllegalArgumentException("VERSIONS_MUST_DIFFER");
  }
}
