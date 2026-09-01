package com.workflowplatform.core.processdefinition.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Domain Policy: Kiểm soát các quy tắc lưu trữ quy trình và bảo vệ running
 * instances.
 */
public final class ProcessArchivePolicy {

    /**
     * Kiểm tra điều kiện lưu trữ:
     * 1. Độ dài lý do (>= 10 ký tự cho lưu trữ thường, >= 20 ký tự cho force
     * archive).
     * 2. Chặn lưu trữ thông thường nếu còn instance đang chạy.
     */
    public void validateArchive(boolean hasRunningInstances, boolean force, String reason) {
        int minReasonLength = force ? 20 : 10;
        if (reason == null || reason.trim().length() < minReasonLength) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Archive reason must be at least " + minReasonLength + " characters long.");
        }

        if (hasRunningInstances && !force) {
            throw BusinessException.of(
                    ErrorCode.INSTANCE_STILL_RUNNING,
                    "Cannot archive process definition because it still has active instances. "
                            + "Complete or terminate them first, or use force archive with administrator privileges.");
        }
    }
}