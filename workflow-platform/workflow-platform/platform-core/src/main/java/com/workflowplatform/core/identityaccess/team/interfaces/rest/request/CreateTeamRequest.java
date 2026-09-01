package com.workflowplatform.core.identityaccess.team.interfaces.rest.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTeamRequest(
        @Size(max = 64, message = "Slug tối đa 64 ký tự")
        String name,

        @NotBlank(message = "Tên hiển thị Team không được để trống")
        @Size(min = 2, max = 120, message = "Tên hiển thị Team phải từ 2 đến 120 ký tự")
        String displayName,

        @Size(max = 500, message = "Mô tả Team không được vượt quá 500 ký tự")
        String description
) {}
