package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.ZeebeIncidentCommandPort;
import org.springframework.stereotype.Component;

@Component
public class ZeebeIncidentCommandAdapter implements ZeebeIncidentCommandPort {

  @Override
  public void resolveIncident(Long zeebeIncidentKey) {
    // Code cũ giữ nguyên — no-op
  }
}
