package com.workflowplatform.core.processinstance.domain.policy;

import org.springframework.stereotype.Component;

@Component
public class BulkTerminateProcessInstancePolicy {

  public void validate(int matchedCount, boolean confirmed, String reason) {
    if (!confirmed) throw new IllegalArgumentException("CONFIRMATION_REQUIRED");
    if (reason == null || reason.trim().length() < 10)
      throw new IllegalArgumentException("REASON_REQUIRED");
    if (matchedCount < 0) throw new IllegalArgumentException("INVALID_MATCHED_COUNT");
  }

  public boolean asyncRequired(int matchedCount) {
    return matchedCount > 100;
  }
}
