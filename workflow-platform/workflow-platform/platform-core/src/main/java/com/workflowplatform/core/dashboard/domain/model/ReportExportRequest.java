package com.workflowplatform.core.dashboard.domain.model;

import com.workflowplatform.core.dashboard.domain.valueobject.ExportFormat;
import com.workflowplatform.core.dashboard.domain.valueobject.ExportScope;
import com.workflowplatform.core.dashboard.domain.valueobject.ReportDateRange;
import java.util.UUID;

public record ReportExportRequest(ExportScope scope, ReportDateRange dateRange, ExportFormat format, UUID processDefinitionId, UUID actorId) {
}
