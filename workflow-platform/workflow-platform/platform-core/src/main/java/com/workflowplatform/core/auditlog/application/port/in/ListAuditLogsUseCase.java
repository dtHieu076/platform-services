package com.workflowplatform.core.auditlog.application.port.in;

import com.workflowplatform.core.auditlog.application.query.ListAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogPageView;

public interface ListAuditLogsUseCase {
    AuditLogPageView execute(ListAuditLogsQuery query);
}
