package com.workflowplatform.core.dashboard.infrastructure.security;

import com.workflowplatform.core.dashboard.application.port.out.CurrentReportActorPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;

import java.util.UUID;

public final class CurrentReportActorAdapter
        implements CurrentReportActorPort {

    private final ActorContextPort actorContext;

    public CurrentReportActorAdapter(
            ActorContextPort actorContext
    ) {
        this.actorContext = actorContext;
    }

    @Override
    public UUID currentActorId() {
        return requireUserActor().actorId();
    }

    private ActorPrincipal requireUserActor() {
        ActorPrincipal actor =
                actorContext.requireCurrentActor();

        if (!actor.isUser()) {
            throw new IllegalStateException(
                    "REPORT_USER_ACTOR_REQUIRED"
            );
        }

        return actor;
    }
}