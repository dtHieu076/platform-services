package com.workflowplatform.core.bpmnevent.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class BpmnMessagePublishPolicy {

  /**
   * Message name + correlation key đều bắt buộc khi publish. Giữ behavior cũ: null environment cũng
   * throw.
   */
  public void validate(String messageName, String correlationKey) {
    if (messageName == null || messageName.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "message publication requires name");
    }
    if (correlationKey == null || correlationKey.isBlank()) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "message publication requires correlation key");
    }
  }
}
