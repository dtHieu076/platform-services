package com.workflowplatform.core.identityaccess.user.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Domain Policy kiểm soát đặc quyền Platform Admin khi reset mật khẩu của người dùng khác (US-056 / BR-003).
 */
public final class AdminPasswordResetPolicy {

    private static final String PLATFORM_ADMIN_ROLE = "platform_admin";
    private static final String RESET_PRIVILEGE_ROLE = "user.password_reset";
    private static final int MIN_REASON_LENGTH = 10;

    /**
     * Xác thực Actor có quyền thực thi Admin Password Reset.
     */
    public void validateAdminPrivilege(Set<String> roles) {
        if (roles == null || roles.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.ACCESS_DENIED,
                    "Bạn không có quyền thực hiện thiết lập lại mật khẩu người dùng");
        }

        boolean authorized = roles.stream()
                .anyMatch(role -> PLATFORM_ADMIN_ROLE.equalsIgnoreCase(role)
                        || RESET_PRIVILEGE_ROLE.equalsIgnoreCase(role));

        if (!authorized) {
            throw new BusinessException(
                    ErrorCode.ACCESS_DENIED,
                    "Chỉ Quản trị viên cấp cao (Platform Admin) mới được phép thiết lập lại mật khẩu người dùng");
        }
    }

    /**
     * Chốt chặn cấm Admin tự reset mật khẩu của chính mình qua luồng Admin (US-056 S2).
     */
    public void validateNotSelfReset(UUID adminId, UUID targetUserId) {
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(targetUserId, "targetUserId");

        if (adminId.equals(targetUserId)) {
            throw new BusinessException(
                    ErrorCode.USE_CHANGE_PASSWORD_INSTEAD,
                    "Không được sử dụng chức năng Quản trị để thiết lập lại mật khẩu của chính mình. Vui lòng sử dụng chức năng tự đổi mật khẩu cá nhân.");
        }
    }

    /**
     * Xác nhận 2 bước cho thao tác rủi ro cao theo chuẩn BR-003:
     * - Lý do >= 10 ký tự
     * - Checkbox xác nhận cam kết rủi ro
     * - Email đối soát trùng khớp tuyệt đối với email tài khoản mục tiêu
     */
    public void validateHighRiskConfirmation(
            String reason,
            boolean confirmRisk,
            String confirmationEmail,
            String actualTargetEmail) {

        if (reason == null || reason.trim().length() < MIN_REASON_LENGTH) {
            throw new BusinessException(
                    ErrorCode.CONFIRMATION_REQUIRED,
                    "Lý do thiết lập lại mật khẩu là bắt buộc và phải có độ dài tối thiểu 10 ký tự");
        }

        if (!confirmRisk) {
            throw new BusinessException(
                    ErrorCode.CONFIRMATION_REQUIRED,
                    "Bắt buộc đánh dấu xác nhận hiểu rõ hậu quả vận hành trước khi thiết lập lại mật khẩu");
        }

        if (confirmationEmail == null || confirmationEmail.isBlank()) {
            throw new BusinessException(
                    ErrorCode.CONFIRMATION_REQUIRED,
                    "Bắt buộc nhập lại chính xác địa chỉ Email của tài khoản mục tiêu để xác nhận");
        }

        String normalizedConfirmation = confirmationEmail.trim().toLowerCase(Locale.ROOT);
        String normalizedActual = actualTargetEmail == null ? "" : actualTargetEmail.trim().toLowerCase(Locale.ROOT);

        if (!normalizedConfirmation.equals(normalizedActual)) {
            throw new BusinessException(
                    ErrorCode.CONFIRMATION_REQUIRED,
                    "Địa chỉ Email đối soát không trùng khớp với tài khoản mục tiêu");
        }
    }
}
