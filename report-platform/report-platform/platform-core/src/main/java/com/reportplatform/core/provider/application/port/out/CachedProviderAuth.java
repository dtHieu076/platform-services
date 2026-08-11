package com.reportplatform.core.provider.application.port.out;

import java.util.UUID;

public record CachedProviderAuth(
        UUID providerId,
        UUID tenantId,
        String providerCode,
        String apiKeyHash,
        boolean providerActive,
        boolean tenantActive
) {}
