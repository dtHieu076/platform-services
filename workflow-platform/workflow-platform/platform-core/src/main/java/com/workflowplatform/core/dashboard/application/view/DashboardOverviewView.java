package com.workflowplatform.core.dashboard.application.view;

import java.math.BigDecimal;
import java.util.List;

public record DashboardOverviewView(
    Integer runningInstanceCount,
    Integer openIncidentCount,
    BigDecimal jobThroughputPerMinute,
    List<TopFailingProcessView> topFailingProcesses,
    Integer serviceOnlineCount,
    Integer serviceOfflineCount) {

    public DashboardOverviewView {
        topFailingProcesses = topFailingProcesses == null ? List.of() : List.copyOf(topFailingProcesses);
    }
}
