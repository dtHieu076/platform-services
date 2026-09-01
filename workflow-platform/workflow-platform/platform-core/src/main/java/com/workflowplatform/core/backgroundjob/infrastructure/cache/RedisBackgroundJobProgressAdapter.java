package com.workflowplatform.core.backgroundjob.infrastructure.cache;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobProgressPort;
import com.workflowplatform.core.shared.application.port.out.CachePort;

import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;

/** Technology-neutral background-job progress lookup. */
public final class RedisBackgroundJobProgressAdapter implements BackgroundJobProgressPort {
    private final CachePort cache;

    public RedisBackgroundJobProgressAdapter(CachePort cache) {
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    @Override
    public OptionalLong currentProcessedCount(UUID id) {
        return cache.get("job:progress:" + id, Long.class)
                .map(OptionalLong::of)
                .orElseGet(OptionalLong::empty);
    }
}
