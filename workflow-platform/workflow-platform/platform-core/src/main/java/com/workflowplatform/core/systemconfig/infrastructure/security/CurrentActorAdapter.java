package com.workflowplatform.core.systemconfig.infrastructure.security;

import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.systemconfig.application.port.out.CurrentActorPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class CurrentActorAdapter implements CurrentActorPort {

  private final ActorContextPort actorContext;

  @Override
  public UUID requireActorId() {
    return requireUserActor().actorId();
  }

  private ActorPrincipal requireUserActor() {
    ActorPrincipal actor = actorContext.requireCurrentActor();

    if (!actor.isUser()) {
      throw new IllegalStateException("SYSTEM_CONFIG_USER_ACTOR_REQUIRED");
    }

    return actor;
  }
}
