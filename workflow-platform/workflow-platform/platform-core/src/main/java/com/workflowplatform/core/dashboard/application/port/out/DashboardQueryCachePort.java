package com.workflowplatform.core.dashboard.application.port.out;

import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import java.util.Optional;
import java.util.UUID;

/** Cache boundary for Dashboard query projections; only cached query result operations belong here. */
public interface DashboardQueryCachePort {

    Optional<DashboardOverviewView> findOverview(UUID environmentId);

    void storeOverview(UUID environmentId, DashboardOverviewView value);

    void evictOverview(UUID environmentId);
}