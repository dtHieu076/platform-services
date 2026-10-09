package com.workflowplatform.core.dashboard.application.mapper;

import com.workflowplatform.core.dashboard.application.view.ServicePerformanceView;
import com.workflowplatform.core.dashboard.domain.model.ServicePerformanceReport;
import org.springframework.stereotype.Component;

@Component
public final class ServicePerformanceViewMapper {
  public ServicePerformanceView toView(ServicePerformanceReport report) {
    return new ServicePerformanceView(
        report.serviceId(),
        report.serviceName(),
        report.throughput(),
        report.errorRate(),
        report.avgResponseTimeMs());
  }
}
