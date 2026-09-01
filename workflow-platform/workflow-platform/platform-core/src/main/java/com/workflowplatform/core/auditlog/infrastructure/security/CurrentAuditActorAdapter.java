package com.workflowplatform.core.auditlog.infrastructure.security;

import com.workflowplatform.core.auditlog.application.port.out.CurrentAuditActorPort;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditActor;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;

public final class CurrentAuditActorAdapter
        implements CurrentAuditActorPort {

    private final ActorContextPort actorContext;

    public CurrentAuditActorAdapter(
            ActorContextPort actorContext
    ) {
        this.actorContext = actorContext;
    }

    @Override
    public AuditActor currentActor() {
        return actorContext.findCurrentActor()
                .map(this::toAuditActor)
                .orElseGet(AuditActor::system);
    }

    private AuditActor toAuditActor(
            ActorPrincipal actor
    ) {
        if (actor.isUser()) {
            return AuditActor.user(actor.actorId());
        }

        if (actor.isService()) {
            return AuditActor.service(actor.actorId());
        }

        return AuditActor.system();
    }
}