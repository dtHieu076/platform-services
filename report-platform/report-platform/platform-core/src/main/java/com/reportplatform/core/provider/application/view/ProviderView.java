package com.reportplatform.core.provider.application.view;

import com.reportplatform.core.provider.domain.model.ProviderStatus;
import com.reportplatform.core.provider.domain.model.RetryBackoffStrategy;

import java.time.Instant;
import java.util.UUID;

public record ProviderView(
        UUID id, UUID tenantId, String providerCode, String name, String description,
        String apiKeyPrefix,
        RetryBackoffStrategy retryStrategy, int retryMaxAttempts,
        long retryInitialDelayMs, long retryMaxDelayMs,
        String callbackUrl,
        ProviderStatus status,
        Instant createdAt, Instant updatedAt
) {}
