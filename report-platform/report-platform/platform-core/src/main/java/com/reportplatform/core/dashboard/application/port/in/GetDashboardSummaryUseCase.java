package com.reportplatform.core.dashboard.application.port.in;

import com.reportplatform.core.dashboard.application.query.GetDashboardSummaryQuery;
import com.reportplatform.core.dashboard.application.view.DashboardSummaryView;

public interface GetDashboardSummaryUseCase {
    DashboardSummaryView execute(GetDashboardSummaryQuery query);
}
