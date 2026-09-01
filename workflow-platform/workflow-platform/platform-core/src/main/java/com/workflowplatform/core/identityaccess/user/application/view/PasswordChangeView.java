package com.workflowplatform.core.identityaccess.user.application.view;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Application View đại diện cho kết quả giao dịch tự đổi mật khẩu thành công.
 */
public record PasswordChangeView(
        UUID userId,
        Instant changedAt,
        boolean success) {

    public PasswordChangeView {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(changedAt, "changedAt");
    }
}
