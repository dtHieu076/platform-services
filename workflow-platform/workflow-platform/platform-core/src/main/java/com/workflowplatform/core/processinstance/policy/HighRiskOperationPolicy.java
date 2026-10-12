package com.workflowplatform.core.processinstance.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class HighRiskOperationPolicy {

  private static final int MIN_REASON_LENGTH = 10;

  public void requireConfirmed(Boolean confirmed) {
    if (!Boolean.TRUE.equals(confirmed)) {
      throw BusinessException.of(
          ErrorCode.CONFIRMATION_REQUIRED, "Confirmation is required for this operation");
    }
  }

  public void requireValidReason(String reason) {
    if (reason == null || reason.trim().length() < MIN_REASON_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Reason must be at least " + MIN_REASON_LENGTH + " characters");
    }
  }
}
