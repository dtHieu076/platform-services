package com.workflowplatform.core.auditlog.application.port.out;

import com.workflowplatform.core.auditlog.domain.valueobject.AuditActor;

public interface CurrentAuditActorPort {
    AuditActor currentActor();
}
