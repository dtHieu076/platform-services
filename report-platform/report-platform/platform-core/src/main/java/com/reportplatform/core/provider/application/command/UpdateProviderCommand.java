package com.reportplatform.core.provider.application.command;

import com.reportplatform.core.provider.domain.model.RetryBackoffStrategy;

import java.util.UUID;

public record UpdateProviderCommand(
        UUID providerId,
        String name,
        String description,
        RetryBackoffStrategy retryStrategy,
        int retryMaxAttempts,
        long retryInitialDelayMs,
        long retryMaxDelayMs,
        String callbackUrl
) {}
