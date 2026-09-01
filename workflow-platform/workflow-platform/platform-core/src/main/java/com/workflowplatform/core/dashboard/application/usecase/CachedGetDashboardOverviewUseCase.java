package com.workflowplatform.core.dashboard.application.usecase;

import com.workflowplatform.core.dashboard.application.port.in.GetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardQueryCachePort;
import com.workflowplatform.core.dashboard.application.query.GetDashboardOverviewQuery;
import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Cache-aside decorator for {@link GetDashboardOverviewUseCase}. */
public final class CachedGetDashboardOverviewUseCase implements GetDashboardOverviewUseCase {

    private final GetDashboardOverviewUseCase delegate;
    private final DashboardEnvironmentPort environments;
    private final DashboardQueryCachePort cache;

    public CachedGetDashboardOverviewUseCase(
            GetDashboardOverviewUseCase delegate,
            DashboardEnvironmentPort environments,
            DashboardQueryCachePort cache
    ) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.environments = Objects.requireNonNull(environments, "environments");
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    @Override
    public DashboardOverviewView execute(GetDashboardOverviewQuery query) {
        GetDashboardOverviewQuery requiredQuery = Objects.requireNonNull(query, "query");
        UUID environmentId = environments.resolve(requiredQuery.environment());

        Optional<DashboardOverviewView> cached = cache.findOverview(environmentId);
        if (cached.isPresent()) {
            return cached.get();
        }

        DashboardOverviewView loaded = delegate.execute(requiredQuery);
        cache.storeOverview(environmentId, loaded);
        return loaded;
    }
}