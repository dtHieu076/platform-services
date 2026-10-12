package com.workflowplatform.core.incident.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class IncidentScopePolicy {

  public void validateReadable(boolean allowed) {
    if (!allowed) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }
  }
}
