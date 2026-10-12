package com.workflowplatform.core.processdefinition.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ArchiveProcessDefinitionRequest(
    boolean force,
    @NotBlank(message = "reason is required")
        @Size(min = 10, max = 2000, message = "reason must be at least 10 characters")
        String reason) {}
