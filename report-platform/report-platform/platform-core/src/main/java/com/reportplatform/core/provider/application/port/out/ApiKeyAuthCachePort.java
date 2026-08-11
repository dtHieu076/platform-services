package com.reportplatform.core.provider.application.port.out;

import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Optional;
import java.util.UUID;

public interface ApiKeyAuthCachePort {
    Optional<CachedProviderAuth> get(ApiKeyPrefix prefix);
    void put(ApiKeyPrefix prefix, CachedProviderAuth value);
    void evictByProviderId(UUID providerId);
    void evictByTenantId(UUID tenantId);
}
