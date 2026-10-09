package com.workflowplatform.core.dashboard.infrastructure.reporting;

import com.workflowplatform.core.dashboard.application.port.out.DashboardReportExportPort;
import com.workflowplatform.core.dashboard.application.view.ExportReportView;
import com.workflowplatform.core.dashboard.domain.model.ReportExportRequest;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class DashboardReportExportAdapter implements DashboardReportExportPort {

  @Override
  public ExportReportView export(UUID environmentId, ReportExportRequest request) {
    UUID backgroundJobId = UUID.randomUUID();
    return new ExportReportView(
        backgroundJobId,
        "accepted",
        null,
        Map.of(
            "environmentId", environmentId,
            "scope", request.scope().value(),
            "format", request.format().value(),
            "processDefinitionId", request.processDefinitionId()));
  }
}
