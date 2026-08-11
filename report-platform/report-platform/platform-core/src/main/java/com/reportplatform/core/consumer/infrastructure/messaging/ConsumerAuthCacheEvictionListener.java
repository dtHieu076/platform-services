package com.reportplatform.core.consumer.infrastructure.messaging;

import com.reportplatform.core.consumer.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.consumer.domain.event.ConsumerApiKeyRotatedEvent;
import com.reportplatform.core.consumer.domain.event.ConsumerDeactivatedEvent;
import com.reportplatform.core.tenant.domain.event.TenantStatusChangedEvent;

import org.springframework.context.event.EventListener;

import java.util.Objects;

/**
 * G4 — invalidate cache tức thì (event-driven). Nghe event có sẵn (§ "feature khác
 * subscribe qua @EventListener"). Không cần prefix trong event nhờ index E1.
 */
public final class ConsumerAuthCacheEvictionListener {

    private final ApiKeyAuthCachePort cache;

    public ConsumerAuthCacheEvictionListener(ApiKeyAuthCachePort cache) {
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    @EventListener
    public void onRotated(ConsumerApiKeyRotatedEvent e) {
        cache.evictByConsumerId(e.consumerId().value());
    }

    @EventListener
    public void onDeactivated(ConsumerDeactivatedEvent e) {
        cache.evictByConsumerId(e.consumerId().value());
    }

    @EventListener
    public void onTenantStatusChanged(TenantStatusChangedEvent e) {
        cache.evictByTenantId(e.tenantId().value());
    }
}
