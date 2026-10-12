package com.workflowplatform.core.incident.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class IncidentBulkRetryPolicy {

  private static final int ASYNC_THRESHOLD = 100;

  public void validate(int matchedCount, String note) {
    if (matchedCount < 0) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Invalid matched count");
    }
  }

  public boolean asyncRequired(int matchedCount) {
    return matchedCount > ASYNC_THRESHOLD;
  }
}
