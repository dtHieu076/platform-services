package com.reportplatform.core.platformconfig.interfaces.rest.dto.request;

import com.reportplatform.core.platformconfig.domain.model.ConfigValueType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateConfigRequest(
        @NotBlank @Size(max = 4000) String rawValue,
        @NotNull ConfigValueType type
) {}
