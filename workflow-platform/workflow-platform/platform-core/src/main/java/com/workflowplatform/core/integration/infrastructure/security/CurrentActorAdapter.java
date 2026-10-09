package com.workflowplatform.core.integration.infrastructure.security;

import com.workflowplatform.core.integration.application.port.out.CurrentActorPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class CurrentActorAdapter implements CurrentActorPort {
  private final ActorContextPort actorContext;

  public UUID currentActorId() {
    return requireUser().actorId();
  }

  public boolean platformAdmin() {
    return requireUser().isPlatformAdmin();
  }

  private ActorPrincipal requireUser() {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    if (!actor.isUser()) throw new IllegalStateException("INTEGRATION_USER_ACTOR_REQUIRED");
    return actor;
  }
}
