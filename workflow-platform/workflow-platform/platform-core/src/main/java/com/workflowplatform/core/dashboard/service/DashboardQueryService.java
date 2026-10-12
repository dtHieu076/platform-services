package com.workflowplatform.core.dashboard.service;

import com.workflowplatform.core.dashboard.dto.response.DashboardOverviewResponse;
import java.util.UUID;

public interface DashboardQueryService {

  DashboardOverviewResponse overview(UUID environmentId);
}
