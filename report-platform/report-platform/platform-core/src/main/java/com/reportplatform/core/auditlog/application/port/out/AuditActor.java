package com.reportplatform.core.auditlog.application.port.out;

import com.reportplatform.core.auditlog.domain.model.ActorType;
import java.util.UUID;

public record AuditActor(ActorType actorType, UUID actorId, String actorLabel) {

    public static AuditActor system() {
        return new AuditActor(ActorType.SYSTEM, null, null);
    }
}