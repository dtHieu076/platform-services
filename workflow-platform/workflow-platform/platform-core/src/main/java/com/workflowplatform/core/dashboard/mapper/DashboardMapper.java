package com.workflowplatform.core.dashboard.mapper;

import com.workflowplatform.core.dashboard.dto.response.DashboardOverviewResponse;
import com.workflowplatform.core.dashboard.dto.response.TopFailingProcessResponse;
import java.math.BigDecimal;
import java.util.List;

/** Mapper gộp cho dashboard. Không dùng entity — chỉ assemble primitive → response. */
public final class DashboardMapper {

  private DashboardMapper() {}

  public static DashboardOverviewResponse toOverview(
      long runningInstanceCount,
      long openIncidentCount,
      BigDecimal jobThroughputPerMinute,
      List<TopFailingProcessResponse> topFailingProcesses,
      long serviceOnlineCount,
      long serviceOfflineCount) {

    return new DashboardOverviewResponse(
        Math.toIntExact(runningInstanceCount),
        Math.toIntExact(openIncidentCount),
        jobThroughputPerMinute,
        topFailingProcesses,
        Math.toIntExact(serviceOnlineCount),
        Math.toIntExact(serviceOfflineCount));
  }
}
