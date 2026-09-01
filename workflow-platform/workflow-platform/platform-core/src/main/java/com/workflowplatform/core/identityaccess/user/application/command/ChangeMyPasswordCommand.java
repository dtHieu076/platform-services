package com.workflowplatform.core.identityaccess.user.application.command;

import java.util.Objects;
import java.util.UUID;

/**
 * Command bất biến chứa dữ liệu yêu cầu tự đổi mật khẩu cá nhân (Self-service - US-055).
 */
public record ChangeMyPasswordCommand(
        UUID userId,
        String currentPassword,
        String newPassword,
        String confirmPassword,
        String ipAddress,
        String userAgent) {

    public ChangeMyPasswordCommand {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(currentPassword, "currentPassword");
        Objects.requireNonNull(newPassword, "newPassword");
        Objects.requireNonNull(confirmPassword, "confirmPassword");

        ipAddress = (ipAddress == null || ipAddress.isBlank()) ? "unknown" : ipAddress.trim();
        userAgent = (userAgent == null || userAgent.isBlank()) ? "unknown" : userAgent.trim();
    }
}
