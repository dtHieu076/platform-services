package com.workflowplatform.core.bpmnevent.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class BpmnSignalBroadcastPolicy {

  public void validate(String signalName) {
    if (signalName == null || signalName.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "signal broadcast requires name");
    }
  }
}
