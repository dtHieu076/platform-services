package com.reportplatform.core.provider.application.view;

import com.reportplatform.core.provider.domain.model.ProviderStatus;

import java.time.Instant;
import java.util.UUID;

public record ProviderSummaryView(
        UUID id, UUID tenantId, String providerCode, String name,
        String apiKeyPrefix, ProviderStatus status, Instant createdAt
) {}
