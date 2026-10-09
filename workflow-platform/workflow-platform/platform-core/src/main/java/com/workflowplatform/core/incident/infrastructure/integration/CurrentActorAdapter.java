package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.CurrentActorPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class CurrentActorAdapter implements CurrentActorPort {
  public UUID currentActorId() {
    return new UUID(0L, 0L);
  }
}
