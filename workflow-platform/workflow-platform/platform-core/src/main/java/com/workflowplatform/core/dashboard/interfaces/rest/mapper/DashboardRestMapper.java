package com.workflowplatform.core.dashboard.interfaces.rest.mapper;

import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import com.workflowplatform.core.dashboard.application.view.TopFailingProcessView;
import com.workflowplatform.core.dashboard.interfaces.rest.response.DashboardOverviewResponse;
import com.workflowplatform.core.dashboard.interfaces.rest.response.TopFailingProcessResponse;

public final class DashboardRestMapper {
    public DashboardOverviewResponse toResponse(DashboardOverviewView view) {
        return new DashboardOverviewResponse(
            view.runningInstanceCount(),
            view.openIncidentCount(),
            view.jobThroughputPerMinute(),
            view.topFailingProcesses().stream().map(this::toResponse).toList(),
            view.serviceOnlineCount(),
            view.serviceOfflineCount());
    }

    private TopFailingProcessResponse toResponse(TopFailingProcessView view) {
        return new TopFailingProcessResponse(view.processDefinitionId(), view.processName(), view.failureCount());
    }
}
