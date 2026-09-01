package com.workflowplatform.core.processdefinition.domain.policy;

import java.util.List;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * A policy for validating BPMN process definitions.
 */
public final class BpmnValidationPolicy {

    /* Kiểm tra nội dung BPMN không được rỗng */
    public void validateContentNotEmpty(String bpmnContent) {
        if (bpmnContent == null || bpmnContent.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "BPMN content must not be empty.");
        }
    }

    /* Dùng khi luồng nghiệp vụ yêu cầu chặn tuyệt đối nếu có lỗi validation */
    public void requireValid(boolean valid, List<String> errors) {
        if (!valid && errors != null && !errors.isEmpty()) {
            throw BusinessException.of(ErrorCode.BPMN_VALIDATION_FAILED, "BPMN file is invalid: " + String.join("; ", errors));
        }
    }
}
