package com.workflowplatform.core.identityaccess.user.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;

public record ChangeMyPasswordRequest(
        @NotBlank(message = "Mật khẩu hiện tại không được để trống")
        String currentPassword,

        @NotBlank(message = "Mật khẩu mới không được để trống")
        String newPassword,

        @NotBlank(message = "Mật khẩu xác nhận không được để trống")
        String confirmPassword) {
}
