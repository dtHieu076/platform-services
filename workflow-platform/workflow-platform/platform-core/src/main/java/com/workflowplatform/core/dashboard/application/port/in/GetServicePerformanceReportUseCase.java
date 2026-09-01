package com.workflowplatform.core.dashboard.application.port.in;

import com.workflowplatform.core.dashboard.application.query.GetServicePerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ServicePerformanceView;
import java.util.List;

public interface GetServicePerformanceReportUseCase {
    List<ServicePerformanceView> execute(GetServicePerformanceReportQuery query);
}
