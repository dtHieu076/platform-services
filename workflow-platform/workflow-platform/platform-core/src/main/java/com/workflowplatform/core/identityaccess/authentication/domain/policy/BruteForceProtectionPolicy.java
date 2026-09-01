package com.workflowplatform.core.identityaccess.authentication.domain.policy;

import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.LoginFailureWindow;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Instant;

/**
 * Domain Policy kiểm soát chốt chặn tấn công Brute-force (US-053 S4).
 * Ngưỡng: 5 lần thất bại liên tiếp trong 15 phút -> Chặn từ lần thứ 6.
 */
public final class BruteForceProtectionPolicy {

    public static final int MAX_CONSECUTIVE_FAILURES = 5;

    public void validateNotBlocked(LoginFailureWindow window, Instant now) {
        if (window != null && window.isLockedAt(now)) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS,
                    "Tài khoản tạm thời bị khóa do đăng nhập sai quá 5 lần liên tiếp. Vui lòng thử lại sau 15 phút."
            );
        }
    }

    public boolean shouldBlock(int failureCount) {
        return failureCount >= MAX_CONSECUTIVE_FAILURES;
    }
}