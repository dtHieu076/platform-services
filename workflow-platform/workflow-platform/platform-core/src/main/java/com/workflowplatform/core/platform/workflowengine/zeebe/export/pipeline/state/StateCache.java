package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class StateCache {

    private final Cache<Object, Object> cache;
    private final boolean statsEnabled;
    private static final ConcurrentHashMap<Class<?>, Integer> SIZE_CACHE = new ConcurrentHashMap<>();

    public StateCache(StateCacheConfig config) {
        this(config, config.maxWeightBytes(), config.maxSizeEntries());
    }

    public StateCache(StateCacheConfig config, long perShardMaxWeight, long perShardMaxSize) {
        Objects.requireNonNull(config, "config");

        this.statsEnabled = Boolean.TRUE.equals(config.recordStats());
        long maxWeight = Math.max(1L, perShardMaxWeight);
        long maxEntries = Math.max(1L, perShardMaxSize);
        int minWeightPerEntry = (int) Math.max(1L, maxWeight / maxEntries);

        Caffeine<Object, Object> builder = Caffeine.newBuilder()
                .maximumWeight(maxWeight)
                .expireAfterWrite(Duration.ofSeconds(config.ttlSeconds()))
                .scheduler(com.github.benmanes.caffeine.cache.Scheduler.systemScheduler())
                .weigher((key, value) -> Math.max(estimateSize(value), minWeightPerEntry));

        if (statsEnabled) {
            builder.recordStats();
        }

        this.cache = builder.build();
    }

    public Optional<Object> get(KeySpace ks, long key) {
        return Optional.ofNullable(cache.getIfPresent(new LongCacheKey(ks, key)));
    }

    public void put(KeySpace ks, long key, Object value) {
        Object cacheKey = new LongCacheKey(ks, key);
        if (value == null) {
            cache.invalidate(cacheKey);
        } else {
            cache.put(cacheKey, value);
        }
    }

    public void invalidate(KeySpace ks, long key) {
        cache.invalidate(new LongCacheKey(ks, key));
    }

    public void clear() {
        cache.invalidateAll();
    }

    public long estimatedSize() {
        return cache.estimatedSize();
    }

    public Optional<CacheStats> stats() {
        return statsEnabled ? Optional.of(cache.stats()) : Optional.empty();
    }

    public void putRaw(KeySpace ks, byte[] rawKey, Object value) {
        Object cacheKey = new RawCacheKey(ks, rawKey);
        if (value == null) {
            cache.invalidate(cacheKey);
        } else {
            cache.put(cacheKey, value);
        }
    }

    private static int estimateSize(Object value) {
        if (value == null)
            return 1;
        return SIZE_CACHE.computeIfAbsent(value.getClass(), StateCache::computeSize);
    }

    private static int computeSize(Class<?> cls) {
        int size = 256;
        if (cls.isRecord()) {
            size += cls.getRecordComponents().length * 32;
        } else {
            size += 20 * 32;
        }
        return size;
    }

    private record LongCacheKey(KeySpace ks, long key) {
    }

    private record RawCacheKey(KeySpace ks, byte[] rawKey) {
        @Override
        public boolean equals(Object o) {
            return o instanceof RawCacheKey other
                    && ks == other.ks
                    && Arrays.equals(rawKey, other.rawKey);
        }

        @Override
        public int hashCode() {
            return Objects.hash(ks, Arrays.hashCode(rawKey));
        }
    }
}