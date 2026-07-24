package com.reportplatform.core.provider.interfaces.rest.dto.response;

import com.reportplatform.core.provider.domain.model.ProviderStatus;

import java.time.Instant;
import java.util.UUID;

public record ProviderSummaryResponse(
        UUID id, UUID tenantId, String providerCode, String name,
        String apiKeyPrefix, ProviderStatus status, Instant createdAt
) {}
