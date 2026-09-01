package com.workflowplatform.core.dashboard.domain.model;

import com.workflowplatform.core.dashboard.application.view.TopFailingProcessView;
import com.workflowplatform.core.dashboard.domain.valueobject.DashboardMetricCount;
import com.workflowplatform.core.dashboard.domain.valueobject.JobThroughputPerMinute;
import java.util.List;

public record DashboardOverview(
    DashboardMetricCount runningInstanceCount,
    DashboardMetricCount openIncidentCount,
    JobThroughputPerMinute jobThroughputPerMinute,
    List<TopFailingProcessView> topFailingProcesses,
    DashboardMetricCount serviceOnlineCount,
    DashboardMetricCount serviceOfflineCount) {

    public DashboardOverview {
        topFailingProcesses = topFailingProcesses == null ? List.of() : List.copyOf(topFailingProcesses);
    }
}
