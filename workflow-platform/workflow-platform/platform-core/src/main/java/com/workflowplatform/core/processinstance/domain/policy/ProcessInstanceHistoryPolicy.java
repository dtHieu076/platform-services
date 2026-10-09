package com.workflowplatform.core.processinstance.domain.policy;

import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceHistoryPolicy {
  public void validate(boolean allowed) {
    if (!allowed) throw new IllegalStateException("ACCESS_DENIED");
  }
}
