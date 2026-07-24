package com.reportplatform.core.consumer.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RegisterConsumerRequest(
        @NotNull UUID tenantId,
        @NotBlank @Pattern(regexp = "^[a-z][a-z0-9_-]{2,63}$") String consumerCode,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1000) String description,
        @Size(max = 500) String webhookUrl
) {}
