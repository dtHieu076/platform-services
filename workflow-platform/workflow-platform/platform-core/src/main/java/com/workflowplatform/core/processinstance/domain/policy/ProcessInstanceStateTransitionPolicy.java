package com.workflowplatform.core.processinstance.domain.policy;

import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceStateTransitionPolicy {
  public void validateRunning(boolean ended) {
    if (ended) throw new IllegalStateException("INSTANCE_ALREADY_ENDED");
  }
}
