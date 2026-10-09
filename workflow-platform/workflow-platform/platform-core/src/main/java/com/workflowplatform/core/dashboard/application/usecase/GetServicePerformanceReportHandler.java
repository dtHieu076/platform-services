package com.workflowplatform.core.dashboard.application.usecase;

import com.workflowplatform.core.dashboard.application.port.in.GetServicePerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardServiceMetricsPort;
import com.workflowplatform.core.dashboard.application.query.GetServicePerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ServicePerformanceView;
import com.workflowplatform.core.dashboard.domain.policy.ReportDateRangePolicy;
import com.workflowplatform.core.dashboard.domain.valueobject.ReportDateRange;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class GetServicePerformanceReportHandler implements GetServicePerformanceReportUseCase {

  private final DashboardEnvironmentPort environments;
  private final DashboardServiceMetricsPort metrics;
  private final ReportDateRangePolicy dateRangePolicy;

  @Override
  public List<ServicePerformanceView> execute(GetServicePerformanceReportQuery query) {
    dateRangePolicy.validate(ReportDateRange.of(query.from(), query.to()));
    var environmentId = environments.resolve(query.environment());
    return metrics.servicePerformance(environmentId, query.from(), query.to());
  }
}
