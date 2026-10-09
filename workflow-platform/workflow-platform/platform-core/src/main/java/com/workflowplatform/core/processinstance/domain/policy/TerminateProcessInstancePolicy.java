package com.workflowplatform.core.processinstance.domain.policy;

import org.springframework.stereotype.Component;

@Component
public class TerminateProcessInstancePolicy {
  public void validate(boolean ended, boolean confirmed, String reason) {
    if (ended) throw new IllegalStateException("INSTANCE_ALREADY_ENDED");
    if (!confirmed) throw new IllegalArgumentException("CONFIRMATION_REQUIRED");
    if (reason == null || reason.trim().length() < 10)
      throw new IllegalArgumentException("REASON_REQUIRED");
  }
}
