package com.workflowplatform.core.dashboard.integration.adapter;

import com.workflowplatform.core.dashboard.dto.response.ExportReportResponse;
import com.workflowplatform.core.dashboard.integration.DashboardReportExportPort;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class DashboardReportExportAdapter implements DashboardReportExportPort {

  @Override
  public ExportReportResponse export(
      UUID environmentId,
      String scope,
      String format,
      Instant from,
      Instant to,
      UUID processDefinitionId,
      UUID actorId) {

    // Code cũ giữ nguyên — placeholder trả jobId random + status "accepted"
    UUID backgroundJobId = UUID.randomUUID();
    return new ExportReportResponse(
        backgroundJobId,
        "accepted",
        null,
        Map.of(
            "environmentId", environmentId,
            "scope", scope,
            "format", format,
            "processDefinitionId", processDefinitionId));
  }
}
