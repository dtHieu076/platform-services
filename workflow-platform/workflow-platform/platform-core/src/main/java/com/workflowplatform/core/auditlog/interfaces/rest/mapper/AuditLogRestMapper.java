package com.workflowplatform.core.auditlog.interfaces.rest.mapper;

import com.workflowplatform.core.auditlog.application.query.ExportAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.query.ListAuditLogsQuery;
import com.workflowplatform.core.auditlog.interfaces.rest.request.ExportAuditLogsRequest;
import com.workflowplatform.core.auditlog.interfaces.rest.request.ListAuditLogsRequest;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class AuditLogRestMapper {

  public ListAuditLogsQuery toQuery(UUID environmentId, ListAuditLogsRequest request) {
    return new ListAuditLogsQuery(
        environmentId,
        request.page(),
        request.pageSize(),
        request.actorUserId(),
        request.action(),
        request.resourceType(),
        request.createdAfter(),
        request.createdBefore());
  }

  public ExportAuditLogsQuery toQuery(UUID environmentId, ExportAuditLogsRequest request) {
    return new ExportAuditLogsQuery(
        environmentId,
        request.actorUserId(),
        request.action(),
        request.resourceType(),
        request.createdAfter(),
        request.createdBefore(),
        100000);
  }
}
