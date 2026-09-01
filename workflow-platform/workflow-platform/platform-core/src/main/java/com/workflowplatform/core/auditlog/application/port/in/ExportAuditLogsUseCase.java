package com.workflowplatform.core.auditlog.application.port.in;

import com.workflowplatform.core.auditlog.application.query.ExportAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogExportView;

public interface ExportAuditLogsUseCase {
    AuditLogExportView execute(ExportAuditLogsQuery query);
}
