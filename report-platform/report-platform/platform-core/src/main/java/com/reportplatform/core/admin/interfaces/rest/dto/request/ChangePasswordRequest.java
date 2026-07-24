package com.reportplatform.core.admin.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank String currentRawPassword,
        @NotBlank @Size(min = 8, max = 128) String newRawPassword
) {}
