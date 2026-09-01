package com.workflowplatform.core.auditlog.application.port.out;

import com.workflowplatform.core.auditlog.application.query.ExportAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.query.GetAuditLogDetailQuery;
import com.workflowplatform.core.auditlog.application.query.ListAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;
import com.workflowplatform.core.auditlog.application.result.AuditLogPageView;
import java.util.List;

public interface AuditLogQueryPort {
    AuditLogPageView list(ListAuditLogsQuery query);
    AuditLogDetailView getDetail(GetAuditLogDetailQuery query);
    List<AuditLogDetailView> exportRows(ExportAuditLogsQuery query);
}
