package com.workflowplatform.core.dashboard.application.port.in;

import com.workflowplatform.core.dashboard.application.query.GetProcessPerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import java.util.List;

public interface GetProcessPerformanceReportUseCase {
    List<ProcessPerformanceView> execute(GetProcessPerformanceReportQuery query);
}
