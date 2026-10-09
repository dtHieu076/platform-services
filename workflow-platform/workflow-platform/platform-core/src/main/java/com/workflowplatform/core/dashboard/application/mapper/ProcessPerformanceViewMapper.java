package com.workflowplatform.core.dashboard.application.mapper;

import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import com.workflowplatform.core.dashboard.domain.model.ProcessPerformanceReport;
import org.springframework.stereotype.Component;

@Component
public final class ProcessPerformanceViewMapper {
  public ProcessPerformanceView toView(ProcessPerformanceReport report) {
    return new ProcessPerformanceView(
        report.processDefinitionId(),
        report.processName(),
        report.avgDurationMs() == null ? null : report.avgDurationMs().value(),
        report.medianDurationMs() == null ? null : report.medianDurationMs().value(),
        report.successRate() == null ? null : report.successRate().value(),
        report.successCount() == null ? null : report.successCount().value(),
        report.failureCount() == null ? null : report.failureCount().value(),
        report.totalCount(),
        report.trend());
  }
}
