package com.workflowplatform.core.identityaccess.authentication.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Domain Policy kiểm tra tính hợp lệ của yêu cầu đăng xuất (US-057 S2).
 */
public final class LogoutPolicy {

    public void validateLogoutToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Chuỗi Token xác thực là bắt buộc khi đăng xuất");
        }
    }
}