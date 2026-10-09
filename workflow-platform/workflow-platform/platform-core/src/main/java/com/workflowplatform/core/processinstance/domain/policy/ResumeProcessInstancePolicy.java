package com.workflowplatform.core.processinstance.domain.policy;

import org.springframework.stereotype.Component;

@Component
public class ResumeProcessInstancePolicy {
  public void validate(boolean suspended) {
    if (!suspended) throw new IllegalStateException("INSTANCE_NOT_SUSPENDED");
  }
}
