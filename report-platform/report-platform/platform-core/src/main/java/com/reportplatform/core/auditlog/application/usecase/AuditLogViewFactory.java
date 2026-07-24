package com.reportplatform.core.auditlog.application.usecase;

import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.domain.model.AuditLog;

final class AuditLogViewFactory {
    private AuditLogViewFactory() {}

    static AuditLogView of(AuditLog a) {
        return new AuditLogView(
                a.id().value(),
                a.occurredAt(),
                a.actorType(),
                a.actorId(),
                a.actorLabel(),
                a.action().value(),
                a.result(),
                a.targetType(),
                a.targetId(),
                a.errorCode(),
                a.metadataJson()
        );
    }
}
