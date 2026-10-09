package com.workflowplatform.core.job.infrastructure.security;

import com.workflowplatform.core.job.application.port.out.CurrentJobViewerPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class CurrentJobViewerAdapter implements CurrentJobViewerPort {

  private final ActorContextPort actorContext;

  @Override
  public UUID currentUserId() {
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
    ActorPrincipal actor = actorContext.requireCurrentActor();

    if (!actor.isUser()) {
      throw new IllegalStateException("JOB_USER_ACTOR_REQUIRED");
    }

    return actor;
  }
}
