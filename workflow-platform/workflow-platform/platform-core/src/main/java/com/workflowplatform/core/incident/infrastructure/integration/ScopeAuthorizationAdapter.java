package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.ScopeAuthorizationPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ScopeAuthorizationAdapter implements ScopeAuthorizationPort {

  public boolean canReadIncident(UUID incidentId) {
    return true;
  }

  public boolean canWriteIncident(UUID incidentId) {
    return true;
  }
}
