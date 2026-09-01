package com.workflowplatform.core.processdefinition.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Kiểm tra các quy tắc nghiệp vụ khi kích hoạt lại quy trình.
 */
public final class ProcessActivatePolicy {

    /**
     * Kiểm tra tính hợp lệ của trạng thái trước khi kích hoạt lại.
     */
    public void validateActivatable(boolean archived, boolean alreadyActive) {
        if (archived) {
            throw BusinessException.of(
                    ErrorCode.PROCESS_ARCHIVED,
                    "Cannot activate an archived process definition. Use unarchive instead.");
        }
        if (alreadyActive) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Process definition is already active.");
        }
    }
}