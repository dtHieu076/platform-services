package com.reportplatform.core.auditlog.interfaces.rest.mapper;

import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.interfaces.rest.dto.response.AuditLogResponse;

public final class AuditLogRestMapper {
    private AuditLogRestMapper() {}

    public static AuditLogResponse toResponse(AuditLogView v) {
        return new AuditLogResponse(
                v.id(), v.occurredAt(), v.actorType(), v.actorId(), v.actorLabel(),
                v.action(), v.result(), v.targetType(), v.targetId(),
                v.errorCode(), v.metadataJson()
        );
    }
}
