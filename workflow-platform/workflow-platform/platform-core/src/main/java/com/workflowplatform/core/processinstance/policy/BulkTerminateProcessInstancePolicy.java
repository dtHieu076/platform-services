package com.workflowplatform.core.processinstance.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class BulkTerminateProcessInstancePolicy {

  private static final int MIN_REASON_LENGTH = 10;

  public void validate(int matchedCount, boolean confirmed, String reason) {
    if (!confirmed) {
      throw BusinessException.of(ErrorCode.CONFIRMATION_REQUIRED, "Confirmation is required");
    }
    if (reason == null || reason.trim().length() < MIN_REASON_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Reason must be at least " + MIN_REASON_LENGTH + " characters");
    }
    if (matchedCount < 0) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Invalid matched count");
    }
  }

  public boolean asyncRequired(int matchedCount) {
    return matchedCount > 100;
  }
}
