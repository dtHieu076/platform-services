package com.workflowplatform.core.identityaccess.user.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminResetUserPasswordRequest(
        @NotBlank(message = "Lý do thiết lập lại mật khẩu là bắt buộc")
        @Size(min = 10, message = "Lý do phải có độ dài tối thiểu 10 ký tự")
        String reason,

        @NotNull(message = "Cờ xác nhận cam kết rủi ro là bắt buộc")
        Boolean confirmRisk,

        @NotBlank(message = "Địa chỉ email đối soát không được để trống")
        String targetEmailConfirmation,

        Boolean forceChangeOnNextLogin) {
}
