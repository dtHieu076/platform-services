package com.workflowplatform.core.dashboard.integration;

import com.workflowplatform.core.dashboard.dto.response.ExportReportResponse;
import java.time.Instant;
import java.util.UUID;

public interface DashboardReportExportPort {

  ExportReportResponse export(
      UUID environmentId,
      String scope,
      String format,
      Instant from,
      Instant to,
      UUID processDefinitionId,
      UUID actorId);
}
