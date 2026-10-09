package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.IdentityLookupPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class IdentityLookupAdapter implements IdentityLookupPort {
  public String displayName(UUID actorId) {
    return actorId == null ? null : actorId.toString();
  }
}
