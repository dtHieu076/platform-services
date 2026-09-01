package com.workflowplatform.core.identityaccess.authentication.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Domain Policy xác thực thông tin đăng nhập theo nguyên tắc chống dò quét định danh (Anti-Enumeration - US-053 S2).
 */
public final class LocalLoginPolicy {

    public static final String GENERIC_AUTHENTICATION_ERROR = "Email hoặc mật khẩu không chính xác";

    public void validateCredentialResult(boolean passwordMatches) {
        if (!passwordMatches) {
            throw new BusinessException(
                    ErrorCode.UNAUTHENTICATED,
                    GENERIC_AUTHENTICATION_ERROR
            );
        }
    }
}