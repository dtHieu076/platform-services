package com.workflowplatform.core.identityaccess.user.application.command;

import java.util.Objects;
import java.util.UUID;

/**
 * Command bất biến chứa dữ liệu yêu cầu Quản trị viên thiết lập lại mật khẩu cho người dùng khác (US-056 / BR-003).
 */
public record AdminResetUserPasswordCommand(
        UUID adminId,
        UUID targetUserId,
        String reason,
        boolean confirmRisk,
        String targetEmailConfirmation,
        boolean forceChangeOnNextLogin,
        String ipAddress,
        String userAgent) {

    public AdminResetUserPasswordCommand {
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(targetUserId, "targetUserId");
        Objects.requireNonNull(reason, "reason");

        ipAddress = (ipAddress == null || ipAddress.isBlank()) ? "unknown" : ipAddress.trim();
        userAgent = (userAgent == null || userAgent.isBlank()) ? "unknown" : userAgent.trim();
    }
}
