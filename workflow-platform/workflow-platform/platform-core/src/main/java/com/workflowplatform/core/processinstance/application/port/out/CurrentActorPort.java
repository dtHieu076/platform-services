package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.shared.application.security.ActorPrincipal;

public interface CurrentActorPort {
  ActorPrincipal requireCurrentActor();
}
