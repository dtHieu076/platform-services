package com.workflowplatform.core.auditlog.application.usecase;

import com.workflowplatform.core.auditlog.application.port.in.ListAuditLogsUseCase;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogQueryPort;
import com.workflowplatform.core.auditlog.application.query.ListAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogPageView;

public final class ListAuditLogsHandler implements ListAuditLogsUseCase {
    private final AuditLogQueryPort queryPort;
    public ListAuditLogsHandler(AuditLogQueryPort queryPort) { this.queryPort = queryPort; }
    public AuditLogPageView execute(ListAuditLogsQuery query) { return queryPort.list(query); }
}
