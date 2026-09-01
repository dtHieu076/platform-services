package com.workflowplatform.core.auditlog.application.port.in;

import com.workflowplatform.core.auditlog.application.query.GetAuditLogDetailQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;

public interface GetAuditLogDetailUseCase {
    AuditLogDetailView execute(GetAuditLogDetailQuery query);
}
