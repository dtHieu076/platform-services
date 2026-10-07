package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.CurrentActorPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.Objects;

public final class CurrentActorAdapter implements CurrentActorPort {

  private final ActorContextPort actorContext;

  public CurrentActorAdapter(ActorContextPort actorContext) {
    this.actorContext = Objects.requireNonNull(actorContext, "actorContext");
  }

  @Override
  public ActorPrincipal requireCurrentActor() {
    return actorContext.requireCurrentActor();
  }
}
