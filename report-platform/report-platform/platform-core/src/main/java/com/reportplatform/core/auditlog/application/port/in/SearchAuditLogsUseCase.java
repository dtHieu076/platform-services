package com.reportplatform.core.auditlog.application.port.in;

import com.reportplatform.core.auditlog.application.query.SearchAuditLogsQuery;
import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.application.view.PageView;

public interface SearchAuditLogsUseCase {
    PageView<AuditLogView> execute(SearchAuditLogsQuery query);
}
