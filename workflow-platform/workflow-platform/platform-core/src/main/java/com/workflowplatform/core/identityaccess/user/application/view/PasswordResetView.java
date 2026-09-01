package com.workflowplatform.core.identityaccess.user.application.view;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Application View đại diện cho kết quả giao dịch Admin Reset mật khẩu thành công.
 * Mang hợp đồng Show-Once Credential (BR-005).
 */
public record PasswordResetView(
        UUID userId,
        String temporaryPassword,
        Instant resetAt,
        boolean mustChangePassword) {

    public PasswordResetView {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(temporaryPassword, "temporaryPassword");
        Objects.requireNonNull(resetAt, "resetAt");
    }
}
