package com.reportplatform.core.platformconfig.infrastructure.cache;

import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigCache;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Impl in-memory với TTL đơn giản. Đủ cho MVP; production có thể swap sang Redis.
 * §7.5: chỉ nằm trong infrastructure; application vẫn dùng port {@link PlatformConfigCache}.
 */
public final class InMemoryPlatformConfigCacheAdapter implements PlatformConfigCache {

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    private final ConcurrentMap<String, Entry> store = new ConcurrentHashMap<>();
    private final Duration ttl;

    public InMemoryPlatformConfigCacheAdapter() {
        this(DEFAULT_TTL);
    }

    public InMemoryPlatformConfigCacheAdapter(Duration ttl) {
        this.ttl = Objects.requireNonNull(ttl);
    }

    @Override
    public Optional<ConfigView> get(ConfigKey key) {
        Entry e = store.get(key.value());
        if (e == null) return Optional.empty();
        if (Instant.now().isAfter(e.expiresAt)) {
            store.remove(key.value(), e);
            return Optional.empty();
        }
        return Optional.of(e.view);
    }

    @Override
    public void put(ConfigKey key, ConfigView view) {
        store.put(key.value(), new Entry(view, Instant.now().plus(ttl)));
    }

    @Override
    public void evict(ConfigKey key) {
        store.remove(key.value());
    }

    private record Entry(ConfigView view, Instant expiresAt) {}
}
