package com.workflowplatform.core.dashboard.application.port.in;

import com.workflowplatform.core.dashboard.application.query.GetDashboardOverviewQuery;
import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;

public interface GetDashboardOverviewUseCase {
    DashboardOverviewView execute(GetDashboardOverviewQuery query);
}
