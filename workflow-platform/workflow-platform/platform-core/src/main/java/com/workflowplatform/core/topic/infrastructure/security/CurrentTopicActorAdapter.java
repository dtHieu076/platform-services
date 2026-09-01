package com.workflowplatform.core.topic.infrastructure.security;

import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.topic.application.port.out.CurrentTopicActorPort;
import java.util.Set;
import java.util.UUID;

public final class CurrentTopicActorAdapter
        implements CurrentTopicActorPort {

    private final ActorContextPort actorContext;

    public CurrentTopicActorAdapter(
            ActorContextPort actorContext
    ) {
        this.actorContext = actorContext;
    }

    @Override
    public UUID currentActorId() {
        return requireUserActor().actorId();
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
                    "TOPIC_USER_ACTOR_REQUIRED"
            );
        }

        return actor;
    }
}