package com.workflowplatform.core.processdefinition.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.time.Duration;
import java.time.Instant;

/**
 * Domain Policy: Kiểm soát điều kiện khôi phục quy trình trong thời hạn ân hạn 30 ngày.
 */
public final class ProcessUnarchivePolicy {

    private static final long MAX_GRACE_PERIOD_DAYS = 30;

    /**
     * Kiểm tra:
     * 1. Quy trình phải đang ở trạng thái ARCHIVED.
     * 2. Thời điểm lưu trữ chưa vượt quá 30 ngày (Grace period).
     * 3. Lý do khôi phục bắt buộc tối thiểu 20 ký tự.
     */
    public void validateUnarchive(boolean isArchived, Instant archivedAt, Instant now, String reason) {
        if (!isArchived) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Process definition is not in archived status.");
        }

        if (reason == null || reason.trim().length() < 20) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Unarchive reason must be at least 20 characters long.");
        }

        if (archivedAt != null) {
            long daysArchived = Duration.between(archivedAt, now).toDays();
            if (daysArchived > MAX_GRACE_PERIOD_DAYS) {
                throw BusinessException.of(
                        ErrorCode.UNARCHIVE_GRACE_PERIOD_EXCEEDED,
                        "Process definition has exceeded the 30-day unarchive grace period.");
            }
        }
    }
}