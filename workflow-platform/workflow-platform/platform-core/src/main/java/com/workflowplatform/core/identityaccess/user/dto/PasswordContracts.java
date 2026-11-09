package com.workflowplatform.core.identityaccess.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class PasswordContracts {

    private PasswordContracts() {
    }

    public record ChangeMyPasswordRequest(
            @NotBlank(message = "Mật khẩu hiện tại không được để trống") String currentPassword,
            @NotBlank(message = "Mật khẩu mới không được để trống") String newPassword,
            @NotBlank(message = "Mật khẩu xác nhận không được để trống") String confirmPassword) {
    }

    public record AdminResetUserPasswordRequest(
            @NotBlank(message = "Lý do là bắt buộc") @Size(min = 10) String reason,
            @NotNull(message = "Cờ xác nhận rủi ro là bắt buộc") Boolean confirmRisk,
            @NotBlank(message = "Email đối soát không được để trống") String targetEmailConfirmation,
            Boolean forceChangeOnNextLogin) {
    }

    public record PasswordChangeResponse(UUID userId, Instant changedAt, String message) {
    }

    public record PasswordResetResponse(
            UUID userId,
            String temporaryPassword,
            Instant resetAt,
            boolean mustChangePassword,
            String warning) {
    }
}