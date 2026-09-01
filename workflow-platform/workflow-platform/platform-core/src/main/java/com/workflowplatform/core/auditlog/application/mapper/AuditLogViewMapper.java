package com.workflowplatform.core.auditlog.application.mapper;

import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;
import com.workflowplatform.core.auditlog.application.result.AuditLogView;

public final class AuditLogViewMapper {
    public AuditLogView toListItem(AuditLogDetailView detail) {
        return new AuditLogView(detail.id(), detail.actorType(), detail.actorUserId(), detail.actorServiceId(),
                detail.actorName(), detail.action(), detail.resourceType(), detail.resourceId(),
                detail.resourceName(), detail.ipAddress(), detail.createdAt());
    }
}
