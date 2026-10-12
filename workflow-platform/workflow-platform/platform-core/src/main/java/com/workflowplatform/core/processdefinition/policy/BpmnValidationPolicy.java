package com.workflowplatform.core.processdefinition.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BpmnValidationPolicy {

  public void validateContentNotEmpty(String bpmnContent) {
    if (bpmnContent == null || bpmnContent.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "BPMN content must not be empty.");
    }
  }

  public void requireValid(boolean valid, List<String> errors) {
    if (!valid && errors != null && !errors.isEmpty()) {
      throw BusinessException.of(
          ErrorCode.BPMN_VALIDATION_FAILED, "BPMN file is invalid: " + String.join("; ", errors));
    }
  }
}
