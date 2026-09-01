package com.workflowplatform.core.dashboard.application.port.out;

import com.workflowplatform.core.dashboard.application.view.ExportReportView;
import com.workflowplatform.core.dashboard.domain.model.ReportExportRequest;
import java.util.UUID;

public interface DashboardReportExportPort {
    ExportReportView export(UUID environmentId, ReportExportRequest request);
}
