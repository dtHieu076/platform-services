package com.workflowplatform.core.incident.infrastructure.zeebe;

import com.workflowplatform.core.incident.application.port.out.ZeebeIncidentCommandPort;
import org.springframework.stereotype.Component;

@Component
public final class ZeebeIncidentCommandAdapter implements ZeebeIncidentCommandPort {
  public void resolveIncident(Long zeebeIncidentKey) {}
}
