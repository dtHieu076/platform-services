package com.workflowplatform.core.processinstance.domain.policy;

import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceScopePolicy {
  public void validateReadable(boolean allowed) {
    if (!allowed) throw new IllegalStateException("ACCESS_DENIED");
  }
}
