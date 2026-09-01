package com.workflowplatform.core.usertask.infrastructure.security;

import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import java.util.Set;
import java.util.UUID;

public final class CurrentUserTaskActorAdapter
        implements CurrentUserTaskActorPort {

    private final ActorContextPort actorContext;

    public CurrentUserTaskActorAdapter(
            ActorContextPort actorContext
    ) {
        this.actorContext = actorContext;
    }

    @Override
    public UUID currentActorId() {
        return requireUserActor().actorId();
    }

    @Override
    public String currentActorName() {
        return requireUserActor().email();
    }

    @Override
    public boolean platformAdmin() {
        return requireUserActor().isPlatformAdmin();
    }

    @Override
    public Set<UUID> scopedTeamIds() {
        return requireUserActor().teamScopeIds();
    }

    private ActorPrincipal requireUserActor() {
        ActorPrincipal actor =
                actorContext.requireCurrentActor();

        if (!actor.isUser()) {
            throw new IllegalStateException(
                    "USER_TASK_USER_ACTOR_REQUIRED"
            );
        }

        return actor;
    }
}