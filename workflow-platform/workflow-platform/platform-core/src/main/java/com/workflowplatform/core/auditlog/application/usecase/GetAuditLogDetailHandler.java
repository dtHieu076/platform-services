package com.workflowplatform.core.auditlog.application.usecase;

import com.workflowplatform.core.auditlog.application.port.in.GetAuditLogDetailUseCase;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogQueryPort;
import com.workflowplatform.core.auditlog.application.query.GetAuditLogDetailQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;

public final class GetAuditLogDetailHandler implements GetAuditLogDetailUseCase {
    private final AuditLogQueryPort queryPort;
    public GetAuditLogDetailHandler(AuditLogQueryPort queryPort) { this.queryPort = queryPort; }
    public AuditLogDetailView execute(GetAuditLogDetailQuery query) { return queryPort.getDetail(query); }
}
