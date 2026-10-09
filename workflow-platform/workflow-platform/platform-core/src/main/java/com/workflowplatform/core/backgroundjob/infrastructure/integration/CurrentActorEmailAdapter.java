package com.workflowplatform.core.backgroundjob.infrastructure.integration;

import com.workflowplatform.core.backgroundjob.application.port.out.CurrentActorEmailPort;
import org.springframework.stereotype.Component;

@Component
public final class CurrentActorEmailAdapter implements CurrentActorEmailPort {
  public String requireEmail() {
    return "system@workflowplatform.local";
  }
}
