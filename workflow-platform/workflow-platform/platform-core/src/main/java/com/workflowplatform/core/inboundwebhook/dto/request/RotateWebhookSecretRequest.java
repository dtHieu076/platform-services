package com.workflowplatform.core.inboundwebhook.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RotateWebhookSecretRequest(
    @NotBlank(message = "New checksum key is required")
        @Size(min = 8, max = 500, message = "Checksum key must be between 8 and 500 characters")
        String newChecksumKey,
    @Size(max = 500, message = "Reason must not exceed 500 characters") String reason) {}
