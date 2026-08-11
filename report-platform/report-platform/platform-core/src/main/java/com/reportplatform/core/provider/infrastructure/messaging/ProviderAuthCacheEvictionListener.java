package com.reportplatform.core.provider.infrastructure.messaging;

import com.reportplatform.core.provider.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.provider.domain.event.ProviderApiKeyRotatedEvent;
import com.reportplatform.core.provider.domain.event.ProviderDeactivatedEvent;
import com.reportplatform.core.tenant.domain.event.TenantStatusChangedEvent;

import org.springframework.context.event.EventListener;

import java.util.Objects;

public final class ProviderAuthCacheEvictionListener {

    private final ApiKeyAuthCachePort cache;

    public ProviderAuthCacheEvictionListener(ApiKeyAuthCachePort cache) {
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    @EventListener
    public void onRotated(ProviderApiKeyRotatedEvent e) {
        cache.evictByProviderId(e.providerId().value());
    }

    @EventListener
    public void onDeactivated(ProviderDeactivatedEvent e) {
        cache.evictByProviderId(e.providerId().value());
    }

    @EventListener
    public void onTenantStatusChanged(TenantStatusChangedEvent e) {
        cache.evictByTenantId(e.tenantId().value());
    }
}
