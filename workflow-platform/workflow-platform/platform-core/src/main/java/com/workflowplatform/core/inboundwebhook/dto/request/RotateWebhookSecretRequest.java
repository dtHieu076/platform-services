package com.workflowplatform.core.inboundwebhook.dto.request;

import jakarta.validation.constraints.Size;

public record RotateWebhookSecretRequest(
    @Size(max = 500, message = "Reason must not exceed 500 characters") String reason) {}
