package com.workflowplatform.core.dashboard.interfaces.rest.response;

import java.math.BigDecimal;
import java.util.List;

public record DashboardOverviewResponse(
    Integer runningInstanceCount,
    Integer openIncidentCount,
    BigDecimal jobThroughputPerMinute,
    List<TopFailingProcessResponse> topFailingProcesses,
    Integer serviceOnlineCount,
    Integer serviceOfflineCount) {
}
