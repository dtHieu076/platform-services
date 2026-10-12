package com.workflowplatform.core.incident.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolveIncidentRequest(
    @NotBlank(message = "Resolution note is required")
        @Size(min = 10, max = 2000, message = "Resolution note must be at least 10 characters")
        String resolutionNote) {}
