package com.workflowplatform.core.identityaccess.authentication.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Instant;

/**
 * Domain Policy kiểm tra tính hợp lệ khi làm mới phiên làm việc (US-057 S1, S3, S4).
 */
public final class TokenRefreshPolicy {

    public void validateRefreshable(
            boolean tokenParsed,
            boolean isRevoked,
            Instant expiresAt,
            Instant now) {
        if (!tokenParsed) {
            throw new BusinessException(
                    ErrorCode.UNAUTHENTICATED,
                    "Token không hợp lệ hoặc sai định dạng");
        }

        if (isRevoked) {
            throw new BusinessException(
                    ErrorCode.UNAUTHENTICATED,
                    "Session đã bị thu hồi. Vui lòng đăng nhập lại.");
        }

        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw new BusinessException(
                    ErrorCode.UNAUTHENTICATED,
                    "Phiên làm việc đã hết hạn hoàn toàn. Vui lòng đăng nhập lại.");
        }
    }
}