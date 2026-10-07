package com.workflowplatform.core.integration.interfaces.rest.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record GenerateServiceCredentialRequest(
    @Size(max = 255, message = "label must not exceed 255 characters") String label,
    @Min(value = 1, message = "expiresInDays must be at least 1") Integer expiresInDays,
    Boolean revokeExisting) {}
