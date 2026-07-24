package com.reportplatform.core.auditlog.application.port.out;

import com.reportplatform.core.auditlog.application.query.SearchAuditLogsQuery;
import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.application.view.PageView;
import com.reportplatform.core.auditlog.domain.model.AuditLogId;

import java.util.Optional;

public interface AuditLogReadModel {
    Optional<AuditLogView> findDetail(AuditLogId id);
    PageView<AuditLogView> search(SearchAuditLogsQuery query);
}
