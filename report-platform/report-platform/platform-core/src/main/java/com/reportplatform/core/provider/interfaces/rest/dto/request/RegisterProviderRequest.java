package com.reportplatform.core.provider.interfaces.rest.dto.request;

import com.reportplatform.core.provider.domain.model.RetryBackoffStrategy;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RegisterProviderRequest(
        @NotNull UUID tenantId,

        @NotBlank
        @Pattern(regexp = "^[a-z][a-z0-9_-]{2,63}$")
        String providerCode,

        @NotBlank @Size(max = 255) String name,
        @Size(max = 1000) String description,

        @NotNull RetryBackoffStrategy retryStrategy,
        @Min(1) @Max(20) int retryMaxAttempts,
        @Positive long retryInitialDelayMs,
        @Positive long retryMaxDelayMs,

        @Size(max = 500) String callbackUrl
) {}
