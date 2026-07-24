package com.workflowplatform.core.dashboard;

import com.workflowplatform.core.dashboard.dto.DashboardOverviewResponse;

/**
 * Service contract for the real-time dashboard use case (UC-53).
 * Implementation reads exclusively from Platform DB shadow records,
 * short-lived caching (5-10s) is recommended.
 */
public interface DashboardService {

    // UC-53: compute the real-time overview metrics for the current environment
    DashboardOverviewResponse getOverview(String environment);
}
