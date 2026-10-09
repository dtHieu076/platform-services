package com.workflowplatform.core.dashboard.application.usecase;

import com.workflowplatform.core.dashboard.application.port.in.GetProcessPerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.application.query.GetProcessPerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import com.workflowplatform.core.dashboard.domain.policy.ReportDateRangePolicy;
import com.workflowplatform.core.dashboard.domain.valueobject.ReportDateRange;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class GetProcessPerformanceReportHandler implements GetProcessPerformanceReportUseCase {

  private final DashboardEnvironmentPort environments;
  private final DashboardProcessInstanceMetricsPort metrics;
  private final ReportDateRangePolicy dateRangePolicy;

  @Override
  public List<ProcessPerformanceView> execute(GetProcessPerformanceReportQuery query) {
    dateRangePolicy.validate(ReportDateRange.of(query.from(), query.to()));
    var environmentId = environments.resolve(query.environment());
    return metrics.processPerformance(
        environmentId, query.processDefinitionId(), query.from(), query.to());
  }
}
