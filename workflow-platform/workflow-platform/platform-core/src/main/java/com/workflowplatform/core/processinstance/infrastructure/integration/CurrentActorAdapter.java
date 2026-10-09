package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.CurrentActorPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentActorAdapter implements CurrentActorPort {

  private final ActorContextPort actorContext;

  @Override
  public ActorPrincipal requireCurrentActor() {
    return actorContext.requireCurrentActor();
  }
}
