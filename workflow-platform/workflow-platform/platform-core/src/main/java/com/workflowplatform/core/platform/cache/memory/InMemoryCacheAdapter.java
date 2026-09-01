package com.workflowplatform.core.platform.cache.memory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.workflowplatform.core.shared.application.port.out.CachePort;

/**
 * Single-process in-memory implementation of {@link CachePort}.
 *
 * <p>Entries are isolated to one JVM and are lost when the process stops.</p>
 */
public final class InMemoryCacheAdapter implements CachePort {

    private final ConcurrentMap<String, CacheEntry> entries = new ConcurrentHashMap<>();
    private final Clock clock;

    public InMemoryCacheAdapter() {
        this(Clock.systemUTC());
    }

    public InMemoryCacheAdapter(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void put(String key, Object value, Duration ttl) {
        String requiredKey = CachePort.requireKey(key);
        Object requiredValue = CachePort.requireValue(value);
        Duration requiredTtl = CachePort.requireTtl(ttl);

        Instant expiresAt = clock.instant().plus(requiredTtl);
        entries.put(requiredKey, new CacheEntry(requiredValue, expiresAt));
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> expectedType) {
        String requiredKey = CachePort.requireKey(key);
        Class<T> requiredType = CachePort.requireType(expectedType);

        CacheEntry entry = activeEntry(requiredKey);
        if (entry == null) {
            return Optional.empty();
        }

        if (!requiredType.isInstance(entry.value())) {
            return Optional.empty();
        }

        return Optional.of(requiredType.cast(entry.value()));
    }

    @Override
    public void evict(String key) {
        entries.remove(CachePort.requireKey(key));
    }

    private CacheEntry activeEntry(String key) {
        CacheEntry entry = entries.get(key);
        if (entry == null) {
            return null;
        }

        if (!entry.expiresAt().isAfter(clock.instant())) {
            entries.remove(key, entry);
            return null;
        }

        return entry;
    }

    private record CacheEntry(Object value, Instant expiresAt) {
        private CacheEntry {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(expiresAt, "expiresAt");
        }
    }
}