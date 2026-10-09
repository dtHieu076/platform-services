package com.workflowplatform.core.dashboard.application.mapper;

import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import com.workflowplatform.core.dashboard.domain.model.DashboardOverview;
import org.springframework.stereotype.Component;

@Component
public final class DashboardOverviewViewMapper {
  public DashboardOverviewView toView(DashboardOverview overview) {
    return new DashboardOverviewView(
        overview.runningInstanceCount().intValue(),
        overview.openIncidentCount().intValue(),
        overview.jobThroughputPerMinute().value(),
        overview.topFailingProcesses(),
        overview.serviceOnlineCount().intValue(),
        overview.serviceOfflineCount().intValue());
  }
}
