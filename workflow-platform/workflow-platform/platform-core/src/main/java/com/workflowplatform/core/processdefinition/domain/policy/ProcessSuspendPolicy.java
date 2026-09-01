package com.workflowplatform.core.processdefinition.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Kiểm tra các quy tắc nghiệp vụ khi thực hiện tạm ngưng quy trình.
 */
public final class ProcessSuspendPolicy {

    /**
     * Kiểm tra tính hợp lệ của trạng thái trước khi tạm ngưng.
     */
    public void validateSuspendable(boolean archived, boolean alreadySuspended, String reason,
            Boolean suspendRunningInstances) {
        if (archived) {
            throw BusinessException.of(
                    ErrorCode.PROCESS_ARCHIVED,
                    "Cannot suspend an archived process definition.");
        }
        if (alreadySuspended) {
            throw BusinessException.of(
                    ErrorCode.PROCESS_ALREADY_SUSPENDED,
                    "Process definition is already in suspended status.");
        }

        // Kiểm tra độ dài lý do theo
        int minReasonLength = Boolean.TRUE.equals(suspendRunningInstances) ? 15 : 10;
        if (reason == null || reason.trim().length() < minReasonLength) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Reason must be at least " + minReasonLength + " characters long.");
        }
    }
}