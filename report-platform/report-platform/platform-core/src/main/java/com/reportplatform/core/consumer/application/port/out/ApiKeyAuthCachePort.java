package com.reportplatform.core.consumer.application.port.out;

import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;

import java.util.Optional;
import java.util.UUID;

/**
 * Cache xác thực API key (read-through). Eviction theo E1: index phụ cho phép
 * evict theo consumerId / tenantId mà event KHÔNG cần mang apiKeyPrefix.
 */
public interface ApiKeyAuthCachePort {
    Optional<CachedConsumerAuth> get(ApiKeyPrefix prefix);
    void put(ApiKeyPrefix prefix, CachedConsumerAuth value);
    void evictByConsumerId(UUID consumerId);
    void evictByTenantId(UUID tenantId);
}
