package com.workflowplatform.core.dashboard.interfaces.rest.mapper;

import com.workflowplatform.core.dashboard.application.command.ExportReportCommand;
import com.workflowplatform.core.dashboard.application.query.GetProcessPerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.query.GetServicePerformanceReportQuery;
import com.workflowplatform.core.dashboard.interfaces.rest.request.ExportReportRequest;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ReportRestMapper {
  public GetProcessPerformanceReportQuery toQuery(
      String environment, UUID processDefinitionId, Instant from, Instant to) {
    return new GetProcessPerformanceReportQuery(environment, processDefinitionId, from, to);
  }

  public GetServicePerformanceReportQuery toQuery(String environment, Instant from, Instant to) {
    return new GetServicePerformanceReportQuery(environment, from, to);
  }

  public ExportReportCommand toCommand(
      String environment, ExportReportRequest request, UUID actorId) {
    return new ExportReportCommand(
        environment,
        request.scope(),
        request.from(),
        request.to(),
        request.format(),
        request.processDefinitionId(),
        actorId);
  }
}
