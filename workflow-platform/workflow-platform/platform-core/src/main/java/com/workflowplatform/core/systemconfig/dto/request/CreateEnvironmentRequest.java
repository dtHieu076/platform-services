package com.workflowplatform.core.systemconfig.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateEnvironmentRequest(
    @NotBlank(message = "Environment name is required")
        @Size(min = 2, max = 100, message = "Name must be 2-100 characters")
        String name,
    @NotBlank(message = "Display name is required") @Size(max = 255) String displayName,
    String description,
    Boolean isProduction) {}
