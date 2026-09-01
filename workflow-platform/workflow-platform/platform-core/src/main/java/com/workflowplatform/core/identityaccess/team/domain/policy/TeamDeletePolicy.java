package com.workflowplatform.core.identityaccess.team.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Locale;

/**
 * Domain Policy kiểm soát điều kiện Orphan Guard và Xác nhận rủi ro cao khi xóa mềm Team (BR-UR09-06, BR-UR09-09).
 */
public final class TeamDeletePolicy {

    private static final int MIN_REASON_LENGTH = 10;

    /**
     * Xác thực Orphan Guard: Không được xóa nếu còn Process, Service, hoặc Topic hoạt động.
     */
    public void validateOrphanGuard(boolean ownsActiveProcess, boolean ownsActiveService, boolean ownsActiveTopic) {
        if (ownsActiveProcess || ownsActiveService || ownsActiveTopic) {
            throw new BusinessException(
                    ErrorCode.OWNER_TEAM_ORPHAN_RISK,
                    "Không thể chấm dứt vòng đời Team: Team vẫn còn sở hữu các Process Definition, Service hoặc Topic đang hoạt động."
            );
        }
    }

    /**
     * Xác nhận rủi ro cao theo chuẩn BR-003:
     * - Lý do xóa >= 10 ký tự
     * - Checkbox hiểu rõ hậu quả
     * - Slug đối soát trùng khớp 100%
     */
    public void validateHighRiskConfirmation(String reason, boolean confirmRisk, String confirmationSlug, String actualSlug) {
        if (reason == null || reason.trim().length() < MIN_REASON_LENGTH) {
            throw new BusinessException(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Lý do xóa Team là bắt buộc và phải có độ dài tối thiểu 10 ký tự."
            );
        }

        if (!confirmRisk) {
            throw new BusinessException(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Bắt buộc đánh dấu xác nhận đã hiểu rõ hậu quả thao tác trước khi xóa Team."
            );
        }

        if (confirmationSlug == null || confirmationSlug.isBlank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Bắt buộc nhập lại mã slug của Team để đối soát xác nhận xóa."
            );
        }

        String normalizedConfirmation = confirmationSlug.trim().toLowerCase(Locale.ROOT);
        String normalizedActual = actualSlug == null ? "" : actualSlug.trim().toLowerCase(Locale.ROOT);

        if (!normalizedConfirmation.equals(normalizedActual)) {
            throw new BusinessException(
                    ErrorCode.INVALID_HIGH_RISK_CONFIRMATION,
                    "Mã slug đối soát không trùng khớp với Team mục tiêu."
            );
        }
    }
}
