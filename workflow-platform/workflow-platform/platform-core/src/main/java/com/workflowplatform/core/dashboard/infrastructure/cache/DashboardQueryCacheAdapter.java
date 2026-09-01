package com.workflowplatform.core.dashboard.infrastructure.cache;

import com.workflowplatform.core.dashboard.application.port.out.DashboardQueryCachePort;
import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import com.workflowplatform.core.shared.application.port.out.CachePort;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Maps Dashboard query-cache semantics to the shared cache primitive. */
public final class DashboardQueryCacheAdapter
        implements DashboardQueryCachePort {

    private static final String FEATURE_NAMESPACE = "dashboard";
    private static final String SCHEMA_VERSION = "v1";
    private static final Duration OVERVIEW_TTL = Duration.ofSeconds(8);

    private final CachePort cache;

    public DashboardQueryCacheAdapter(CachePort cache) {
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    @Override
    public Optional<DashboardOverviewView> findOverview(UUID environmentId) {
        return cache.get(overviewKey(environmentId), DashboardOverviewView.class);
    }

    @Override
    public void storeOverview(UUID environmentId, DashboardOverviewView value) {
        cache.put(
                overviewKey(environmentId),
                Objects.requireNonNull(value, "value"),
                OVERVIEW_TTL
        );
    }

    @Override
    public void evictOverview(UUID environmentId) {
        cache.evict(overviewKey(environmentId));
    }

    private String overviewKey(UUID environmentId) {
        UUID requiredEnvironmentId = Objects.requireNonNull(environmentId, "environmentId");
        return FEATURE_NAMESPACE + ":" + SCHEMA_VERSION + ":overview:environment:" + requiredEnvironmentId;
    }
}