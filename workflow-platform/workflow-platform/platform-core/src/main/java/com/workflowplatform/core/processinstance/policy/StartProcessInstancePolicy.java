package com.workflowplatform.core.processinstance.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class StartProcessInstancePolicy {

  public void requireProcessActive(boolean processActive) {
    if (!processActive) {
      throw BusinessException.of(ErrorCode.PROCESS_NOT_ACTIVE, "Process definition is not active");
    }
  }
}
