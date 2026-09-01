package com.workflowplatform.core.identityaccess.user.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Domain Policy kiểm tra độ phức tạp của mật khẩu, đối soát mật khẩu xác nhận
 * và chống tái sử dụng mật khẩu (US-055 S3, S4).
 */
public final class UserPasswordPolicy {

    private static final int MIN_LENGTH = 8;
    private static final Pattern HAS_UPPERCASE = Pattern.compile(".*[A-Z].*");
    private static final Pattern HAS_DIGIT = Pattern.compile(".*[0-9].*");
    private static final Pattern HAS_SPECIAL = Pattern.compile(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*");

    /**
     * Kiểm tra độ mạnh của mật khẩu theo chuẩn US-055 S3 (>= 8 ký tự, 1 hoa, 1 số, 1 ký tự đặc biệt).
     */
    public void validatePasswordPolicy(String password) {
        if (password == null || password.isBlank()) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_POLICY_VIOLATION,
                    "Mật khẩu mới không được để trống");
        }

        if (password.length() < MIN_LENGTH) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_POLICY_VIOLATION,
                    "Mật khẩu phải có độ dài tối thiểu 8 ký tự");
        }

        if (!HAS_UPPERCASE.matcher(password).matches()) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_POLICY_VIOLATION,
                    "Mật khẩu phải chứa ít nhất 01 chữ cái viết hoa");
        }

        if (!HAS_DIGIT.matcher(password).matches()) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_POLICY_VIOLATION,
                    "Mật khẩu phải chứa ít nhất 01 chữ số");
        }

        if (!HAS_SPECIAL.matcher(password).matches()) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_POLICY_VIOLATION,
                    "Mật khẩu phải chứa ít nhất 01 ký tự đặc biệt");
        }
    }

    /**
     * Kiểm tra mật khẩu mới và mật khẩu xác nhận phải trùng khớp hoàn toàn.
     */
    public void validateConfirmation(String newPassword, String confirmPassword) {
        Objects.requireNonNull(newPassword, "newPassword");
        if (confirmPassword == null || !newPassword.equals(confirmPassword)) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_CONFIRMATION_MISMATCH,
                    "Mật khẩu xác nhận không trùng khớp với mật khẩu mới");
        }
    }

    /**
     * Kiểm tra cấm tái sử dụng mật khẩu hiện tại hoặc 3 mật khẩu gần nhất (US-055 S4).
     */
    public void validateNotReused(boolean matchesCurrent, boolean matchesAnyRecentHistory) {
        if (matchesCurrent || matchesAnyRecentHistory) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_HISTORY_VIOLATION,
                    "Không được sử dụng lại mật khẩu hiện tại hoặc 3 mật khẩu đã sử dụng gần nhất");
        }
    }

    /**
     * Kiểm tra tài khoản có mật khẩu nội bộ để tự đổi mật khẩu (US-055 S5).
     */
    public void validateHasLocalPassword(boolean hasLocalPassword) {
        if (!hasLocalPassword) {
            throw new BusinessException(
                    ErrorCode.NO_LOCAL_PASSWORD,
                    "Tài khoản định danh qua SSO, vui lòng đổi mật khẩu tại nhà cung cấp định danh doanh nghiệp");
        }
    }

    /**
     * Xác thực mật khẩu hiện tại khớp với mật khẩu lưu trong CSDL (US-055 S2).
     */
    public void validateCurrentPasswordMatches(boolean matches) {
        if (!matches) {
            throw new BusinessException(
                    ErrorCode.CURRENT_PASSWORD_MISMATCH,
                    "Mật khẩu hiện tại không chính xác");
        }
    }
}
