package com.workflow_platform.core.environment.dto;

import lombok.Value;
import jakarta.validation.constraints.NotBlank;

@Value
public class CreateEnvironmentRequest {
    @NotBlank(message = "Name is required")
    String name;
    @NotBlank(message = "Display name is required")
    String displayName;
    String description;
    Boolean isProduction;
}
