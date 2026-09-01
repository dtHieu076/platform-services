package com.workflowplatform.core.identityaccess.team.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DeleteTeamRequest(
        @NotBlank(message = "Lý do xóa Team là bắt buộc")
        @Size(min = 10, message = "Lý do xóa phải có độ dài tối thiểu 10 ký tự")
        String reason,

        @NotNull(message = "Cờ xác nhận rủi ro là bắt buộc")
        Boolean confirmRisk,

        @NotBlank(message = "Mã slug đối soát không được để trống")
        String slugConfirmation
) {}
