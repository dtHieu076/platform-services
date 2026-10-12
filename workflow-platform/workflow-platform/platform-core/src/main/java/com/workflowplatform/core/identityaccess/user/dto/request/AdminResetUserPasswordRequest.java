package com.workflowplatform.core.identityaccess.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminResetUserPasswordRequest(
    @NotBlank(message = "Lý do là bắt buộc") @Size(min = 10) String reason,
    @NotNull(message = "Cờ xác nhận rủi ro là bắt buộc") Boolean confirmRisk,
    @NotBlank(message = "Email đối soát không được để trống") String targetEmailConfirmation,
    Boolean forceChangeOnNextLogin) {}
