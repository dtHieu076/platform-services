package com.reportplatform.core.platformconfig.interfaces.rest.dto.request;

import com.reportplatform.core.platformconfig.domain.model.ConfigValueType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateConfigRequest(
        @NotBlank @Pattern(regexp = "^[a-z][a-z0-9_.]{2,127}$") String key,
        @NotBlank @Size(max = 4000) String rawValue,
        @NotNull ConfigValueType type,
        @Size(max = 500) String description
) {}
