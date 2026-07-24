package com.reportplatform.core.auditlog.application.port.in;

import com.reportplatform.core.auditlog.application.query.GetAuditLogQuery;
import com.reportplatform.core.auditlog.application.view.AuditLogView;

public interface GetAuditLogUseCase {
    AuditLogView execute(GetAuditLogQuery query);
}
